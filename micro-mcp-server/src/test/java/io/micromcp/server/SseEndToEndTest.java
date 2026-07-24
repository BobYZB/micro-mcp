package io.micromcp.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import io.micromcp.adapter.AdapterConfig;
import io.micromcp.transport.TransportConfig;
import io.micromcp.transport.sse.SseTransport;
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * End-to-end SSE integration test: starts a real REST service and a real MCP server,
 * then drives the spec §5 flow over SSE: initialize → tools/list → tools/call.
 */
@SuppressWarnings("restriction")
public class SseEndToEndTest {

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
    public void testEndToEndSseInitializeToolsListAndCall() throws Exception {
        HttpURLConnection sseConnection = openSseConnection();
        try {
            InputStream inputStream = sseConnection.getInputStream();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(inputStream, StandardCharsets.UTF_8));

            String postUrl = readEndpointEvent(reader);
            assertNotNull("Expected endpoint event", postUrl);

            postMessage(postUrl, initializeRequest(1));
            String initResponse = waitForMessage(reader, 1);
            assertNotNull("Expected initialize response", initResponse);
            assertTrue("Expected protocolVersion in initialize response",
                    initResponse.contains("protocolVersion"));

            postMessage(postUrl, initializedNotification());

            postMessage(postUrl, toolsListRequest(2));
            String toolsResponse = waitForMessage(reader, 2);
            assertNotNull("Expected tools/list response", toolsResponse);
            assertTrue("Expected users_getById tool",
                    toolsResponse.contains("\"name\":\"users_getById\""));

            postMessage(postUrl, toolCallRequest(3, "users_getById", "{\"id\":\"42\"}"));
            String callResponse = waitForMessage(reader, 3);
            assertNotNull("Expected tools/call response", callResponse);
            assertTrue("Expected user data in call response", callResponse.contains("Alice"));
        } finally {
            sseConnection.disconnect();
        }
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
                } else if ("POST".equalsIgnoreCase(method) && "/api/users".equals(path)) {
                    response = "{\"created\":true,\"id\":123}";
                    status = 201;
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
        transportConfig.setType("sse");
        transportConfig.setHost("127.0.0.1");
        transportConfig.setPort(mcpPort);
        transportConfig.setBasePath("/mcp");

        mcpServer = McpServer.builder()
                .transport(new SseTransport(transportConfig))
                .serverName("e2e-test")
                .serverVersion("1.0.0")
                .restAdapter(restConfig)
                .scanPackage("io.micromcp.server.fixture")
                .build();
        mcpServer.start();
    }

    private HttpURLConnection openSseConnection() throws IOException {
        URL url = new URL("http://127.0.0.1:" + mcpPort + "/mcp/sse");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");
        connection.setRequestProperty("Accept", "text/event-stream");
        connection.setReadTimeout(30000);
        connection.setConnectTimeout(5000);
        connection.setDoInput(true);
        return connection;
    }

    private String readEndpointEvent(BufferedReader reader) throws IOException {
        String event = null;
        String data = null;
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.startsWith("event: ")) {
                event = line.substring(7);
            } else if (line.startsWith("data: ")) {
                data = line.substring(6);
            } else if (line.isEmpty()) {
                if ("endpoint".equals(event)) {
                    return data;
                }
                event = null;
                data = null;
            }
        }
        return null;
    }

    private String waitForMessage(BufferedReader reader, int id) throws IOException {
        String target = "\"id\":" + id;
        String event = null;
        String data = null;
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.startsWith("event: ")) {
                event = line.substring(7);
            } else if (line.startsWith("data: ")) {
                data = line.substring(6);
            } else if (line.isEmpty()) {
                if ("message".equals(event) && data != null && data.contains(target)) {
                    return data;
                }
                event = null;
                data = null;
            }
        }
        return null;
    }

    private void postMessage(String postUrl, String json) throws IOException {
        URL url = new URL(postUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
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
        assertEquals("POST should be accepted", 202, code);
        connection.disconnect();
    }

    private String initializeRequest(int id) {
        return "{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"method\":\"initialize\",\"params\":{"
                + "\"protocolVersion\":\"2024-11-05\",\"capabilities\":{},\"clientInfo\":{\"name\":\"e2e-test\",\"version\":\"1.0.0\"}"
                + "}}";
    }

    private String initializedNotification() {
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
}
