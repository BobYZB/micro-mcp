package io.micromcp.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import io.micromcp.adapter.AdapterConfig;
import io.micromcp.core.ProtocolVersion;
import io.micromcp.transport.TransportConfig;
import io.micromcp.transport.streamablehttp.StreamableHttpTransport;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * End-to-end test for the MCP 2026-07-28 (modern) stateless path over Streamable HTTP.
 */
@SuppressWarnings("restriction")
public class ModernEndToEndTest {

    private HttpServer mockRestServer;
    private McpServer mcpServer;
    private int restPort;
    private int mcpPort;

    @Before
    public void setUp() throws Exception {
        restPort = findFreePort();
        mcpPort = findFreePort();
        startMockRestServer();
        startMcpServer();
    }

    @After
    public void tearDown() {
        if (mcpServer != null && mcpServer.isRunning()) {
            mcpServer.stop();
        }
        if (mockRestServer != null) {
            mockRestServer.stop(0);
        }
    }

    @Test
    public void modernClientCanDiscoverAndCallTool() throws Exception {
        HttpResponse discover = postJson(discoverRequest(1), modernHeaders());
        assertEquals(200, discover.code);
        assertTrue("Expected protocolVersion in discover response", discover.body.contains("protocolVersion"));
        assertNull("Modern responses must not include Mcp-Session-Id",
                discover.header(StreamableHttpTransport.MCP_SESSION_ID));

        HttpResponse tools = postJson(toolsListRequest(2), modernHeaders());
        assertEquals(200, tools.code);
        assertTrue("Expected users_getById tool", tools.body.contains("\"name\":\"users_getById\""));
        assertNull("Modern responses must not include Mcp-Session-Id",
                tools.header(StreamableHttpTransport.MCP_SESSION_ID));

        HttpResponse call = postJson(toolCallRequest(3, "users_getById", "{\"id\":\"42\"}"), modernHeaders());
        assertEquals(200, call.code);
        assertTrue("Expected user data in call response", call.body.contains("Alice"));
        assertNull("Modern responses must not include Mcp-Session-Id",
                call.header(StreamableHttpTransport.MCP_SESSION_ID));
    }

    @Test
    public void modernInitializeReturnsMethodNotFound() throws Exception {
        HttpResponse response = postJson(legacyInitializeRequest(1), modernHeaders());
        assertEquals(200, response.code);
        assertTrue("Expected METHOD_NOT_FOUND for initialize in modern era",
                response.body.contains("\"code\":-32601"));
    }

    @Test
    public void legacyClientCanStillHandshakeOnSameServer() throws Exception {
        HttpResponse init = postJson(legacyInitializeRequest(1), legacyHeaders());
        assertEquals(200, init.code);
        assertTrue("Expected protocolVersion in legacy initialize response", init.body.contains("protocolVersion"));
        String sessionId = init.header(StreamableHttpTransport.MCP_SESSION_ID);
        assertNotNull("Legacy responses must include Mcp-Session-Id", sessionId);

        HttpResponse notification = postJson(legacyInitializedNotification(), legacyHeaders(sessionId));
        assertEquals(202, notification.code);

        HttpResponse tools = postJson(toolsListRequest(2), legacyHeaders(sessionId));
        assertEquals(200, tools.code);
        assertTrue("Expected users_getById tool", tools.body.contains("\"name\":\"users_getById\""));
    }

    private void startMockRestServer() throws Exception {
        mockRestServer = HttpServer.create(new InetSocketAddress("127.0.0.1", restPort), 0);
        mockRestServer.createContext("/api/users", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                String method = exchange.getRequestMethod();
                String path = exchange.getRequestURI().getPath();
                String response;
                int status;
                if ("GET".equalsIgnoreCase(method) && path.matches("/api/users/[^/]+")) {
                    String id = path.substring(path.lastIndexOf('/') + 1);
                    response = "{\"id\":\"" + id + "\",\"name\":\"Alice\"}";
                    status = 200;
                } else {
                    response = "{\"error\":\"not found\"}";
                    status = 404;
                }
                writeJsonResponse(exchange, status, response);
            }
        });
        mockRestServer.setExecutor(null);
        mockRestServer.start();
    }

    private void writeJsonResponse(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        OutputStream os = exchange.getResponseBody();
        try {
            os.write(bytes);
        } finally {
            os.close();
        }
    }

    private void startMcpServer() throws Exception {
        AdapterConfig restConfig = new AdapterConfig();
        restConfig.setBaseUrl("http://127.0.0.1:" + restPort);
        restConfig.setConnectTimeout(2000);
        restConfig.setReadTimeout(5000);

        TransportConfig transportConfig = new TransportConfig();
        transportConfig.setType("streamable-http");
        transportConfig.setHost("127.0.0.1");
        transportConfig.setPort(mcpPort);
        transportConfig.setBasePath("/mcp");

        mcpServer = McpServer.builder()
                .transport(new StreamableHttpTransport(transportConfig))
                .serverName("modern-e2e-test")
                .serverVersion("1.0.0")
                .protocolVersion(ProtocolVersion.DEFAULT_MODERN.getValue())
                .restAdapter(restConfig)
                .scanPackage("io.micromcp.server.fixture")
                .build();
        mcpServer.start();
    }

    private Map<String, String> modernHeaders() {
        Map<String, String> headers = new java.util.HashMap<String, String>();
        headers.put(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2026-07-28");
        return headers;
    }

    private Map<String, String> legacyHeaders() {
        Map<String, String> headers = new java.util.HashMap<String, String>();
        headers.put(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2025-11-25");
        return headers;
    }

    private Map<String, String> legacyHeaders(String sessionId) {
        Map<String, String> headers = legacyHeaders();
        headers.put(StreamableHttpTransport.MCP_SESSION_ID, sessionId);
        return headers;
    }

    private HttpResponse postJson(String json, Map<String, String> extraHeaders) throws IOException {
        URL url = new URL("http://127.0.0.1:" + mcpPort + "/mcp");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
        if (extraHeaders != null) {
            for (Map.Entry<String, String> entry : extraHeaders.entrySet()) {
                connection.setRequestProperty(entry.getKey(), entry.getValue());
            }
        }
        connection.setDoOutput(true);
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(5000);
        OutputStream os = connection.getOutputStream();
        try {
            os.write(json.getBytes(StandardCharsets.UTF_8));
        } finally {
            os.close();
        }

        int code = connection.getResponseCode();
        InputStream stream = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
        StringBuilder body = new StringBuilder();
        if (stream != null) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
            reader.close();
        }
        Map<String, List<String>> responseHeaders = connection.getHeaderFields();
        connection.disconnect();
        return new HttpResponse(code, body.toString(), responseHeaders);
    }

    private String discoverRequest(int id) {
        return "{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"method\":\"server/discover\"}";
    }

    private String legacyInitializeRequest(int id) {
        return "{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"method\":\"initialize\",\"params\":{"
                + "\"protocolVersion\":\"2025-11-25\",\"capabilities\":{},\"clientInfo\":{\"name\":\"e2e-test\",\"version\":\"1.0.0\"}"
                + "}}";
    }

    private String legacyInitializedNotification() {
        return "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}";
    }

    private String toolsListRequest(int id) {
        return "{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"method\":\"tools/list\"}";
    }

    private String toolCallRequest(int id, String name, String argumentsJson) {
        return "{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"method\":\"tools/call\",\"params\":{"
                + "\"name\":\"" + name + "\",\"arguments\":" + argumentsJson + "}}";
    }

    private static int findFreePort() throws Exception {
        ServerSocket socket = new ServerSocket(0);
        try {
            return socket.getLocalPort();
        } finally {
            socket.close();
        }
    }

    private static final class HttpResponse {
        final int code;
        final String body;
        private final Map<String, List<String>> headers;

        HttpResponse(int code, String body, Map<String, List<String>> headers) {
            this.code = code;
            this.body = body;
            this.headers = headers;
        }

        String header(String name) {
            if (headers == null) {
                return null;
            }
            for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
                if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(name)) {
                    List<String> values = entry.getValue();
                    if (values != null && !values.isEmpty()) {
                        return values.get(0);
                    }
                }
            }
            return null;
        }
    }
}
