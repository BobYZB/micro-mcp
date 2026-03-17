package io.micromcp.integration;

import io.micromcp.core.*;
import io.micromcp.protocol.*;
import io.micromcp.server.*;
import io.micromcp.transport.sse.SseTransport;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.*;
import java.net.*;
import java.util.*;

import static org.junit.Assert.*;

/**
 * 集成测试：SSE 完整流程
 * 启动内嵌服务器 → SSE 订阅 → POST initialize → tools/list → tools/call → 验证响应
 */
public class SseIntegrationTest {

    private McpServer server;
    private int port;
    private String sessionId;
    private JsonRpcCodec codec;

    private int findFreePort() throws IOException {
        try (ServerSocket s = new ServerSocket(0)) {
            return s.getLocalPort();
        }
    }

    @Before
    public void setUp() throws Exception {
        port = findFreePort();
        codec = new JsonRpcCodec();

        DefaultMcpRegistry registry = new DefaultMcpRegistry();

        // 注册一个测试工具
        ToolDefinition tool = new ToolDefinition();
        tool.setName("echo_tool");
        tool.setDescription("回显输入");
        JsonSchema schema = new JsonSchema();
        schema.setType("object");
        tool.setInputSchema(schema);
        tool.setInvoker(args -> {
            ContentItem item = new ContentItem();
            item.setType("text");
            item.setText("echo: " + args.getOrDefault("message", ""));
            ToolResult result = new ToolResult();
            result.setContent(Collections.singletonList(item));
            result.setError(false);
            return result;
        });
        registry.registerTool(tool);

        server = new McpServerBuilder()
                .serverName("integration-test-server")
                .serverVersion("1.0.0")
                .transport(new SseTransport(port, "/mcp"))
                .registry(registry)
                .build();
        server.start();
    }

    @After
    public void tearDown() {
        if (server != null) server.stop();
    }

    private String connectSseAndGetSessionId() throws Exception {
        URL url = new URL("http://localhost:" + port + "/mcp/sse");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setConnectTimeout(2000);
        conn.setReadTimeout(1000);
        conn.setRequestMethod("GET");

        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        int linesRead = 0;
        try {
            while ((line = reader.readLine()) != null && linesRead < 10) {
                sb.append(line).append("\n");
                linesRead++;
                if (line.contains("sessionId")) break;
            }
        } catch (IOException e) {
            // timeout expected
        }
        conn.disconnect();

        String raw = sb.toString();
        int start = raw.indexOf("\"sessionId\":\"") + 13;
        int end = raw.indexOf("\"", start);
        if (start > 13 && end > start) {
            return raw.substring(start, end);
        }
        return null;
    }

    private String postMessage(String sessionId, String json) throws Exception {
        URL url = new URL("http://localhost:" + port + "/mcp/messages?sessionId=" + sessionId);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setConnectTimeout(2000);
        conn.setReadTimeout(2000);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.getOutputStream().write(json.getBytes("UTF-8"));
        conn.getOutputStream().flush();
        int code = conn.getResponseCode();
        conn.disconnect();
        return String.valueOf(code);
    }

    @Test
    public void testServerIsRunning() {
        assertTrue(server.isRunning());
    }

    @Test
    public void testSseEndpointReturns200() throws Exception {
        URL url = new URL("http://localhost:" + port + "/mcp/sse");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setConnectTimeout(2000);
        conn.setReadTimeout(500);
        assertEquals(200, conn.getResponseCode());
        conn.disconnect();
    }

    @Test
    public void testSseEndpointReturnsEventStream() throws Exception {
        URL url = new URL("http://localhost:" + port + "/mcp/sse");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setConnectTimeout(2000);
        conn.setReadTimeout(500);
        conn.getResponseCode();
        String contentType = conn.getHeaderField("Content-Type");
        assertTrue(contentType != null && contentType.contains("text/event-stream"));
        conn.disconnect();
    }

    @Test
    public void testSseInitialEventContainsSessionId() throws Exception {
        String sid = connectSseAndGetSessionId();
        assertNotNull("Should receive sessionId in initial SSE event", sid);
        assertFalse(sid.isEmpty());
    }

    @Test
    public void testPostInitializeReturns202() throws Exception {
        String sid = connectSseAndGetSessionId();
        assertNotNull(sid);

        JsonRpcRequest req = new JsonRpcRequest();
        req.setJsonrpc("2.0");
        req.setId(1);
        req.setMethod("initialize");
        req.setParams(new HashMap<>());

        String code = postMessage(sid, codec.encodeRequest(req));
        assertEquals("202", code);
    }

    @Test
    public void testPostToolsListReturns202() throws Exception {
        String sid = connectSseAndGetSessionId();
        assertNotNull(sid);

        JsonRpcRequest req = new JsonRpcRequest();
        req.setJsonrpc("2.0");
        req.setId(2);
        req.setMethod("tools/list");
        req.setParams(new HashMap<>());

        String code = postMessage(sid, codec.encodeRequest(req));
        assertEquals("202", code);
    }

    @Test
    public void testMessagesEndpointRejectsGet() throws Exception {
        URL url = new URL("http://localhost:" + port + "/mcp/messages");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(2000);
        conn.setReadTimeout(2000);
        assertEquals(405, conn.getResponseCode());
        conn.disconnect();
    }

    @Test
    public void testStopServerSetsNotRunning() throws Exception {
        server.stop();
        assertFalse(server.isRunning());
    }
}
