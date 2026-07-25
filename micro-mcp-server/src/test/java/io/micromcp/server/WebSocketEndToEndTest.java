package io.micromcp.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import io.micromcp.adapter.AdapterConfig;
import io.micromcp.transport.TransportConfig;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * End-to-end WebSocket integration test: starts a real REST service and a real MCP server,
 * then drives the spec flow over a single WebSocket connection:
 * initialize → notifications/initialized → tools/list → tools/call.
 */
@SuppressWarnings("restriction")
public class WebSocketEndToEndTest {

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
    public void testEndToEndWebSocketInitializeToolsListAndCall() throws Exception {
        TestWebSocketClient client = new TestWebSocketClient(
                new URI("ws://127.0.0.1:" + mcpPort + "/mcp"));
        assertTrue("Client should connect", client.connectBlocking(5, TimeUnit.SECONDS));

        client.send(initializeRequest(1));
        String initResponse = client.awaitResponseWithId(1, 5, TimeUnit.SECONDS);
        assertNotNull("Expected initialize response", initResponse);
        assertTrue("Expected protocolVersion in initialize response",
                initResponse.contains("protocolVersion"));

        client.send(initializedNotification());

        client.send(toolsListRequest(2));
        String toolsResponse = client.awaitResponseWithId(2, 5, TimeUnit.SECONDS);
        assertNotNull("Expected tools/list response", toolsResponse);
        assertTrue("Expected users_getById tool",
                toolsResponse.contains("\"name\":\"users_getById\""));

        client.send(toolCallRequest(3, "users_getById", "{\"id\":\"42\"}"));
        String callResponse = client.awaitResponseWithId(3, 5, TimeUnit.SECONDS);
        assertNotNull("Expected tools/call response", callResponse);
        assertTrue("Expected user data in call response", callResponse.contains("Alice"));

        client.close();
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
        transportConfig.setType("websocket");
        transportConfig.setHost("127.0.0.1");
        transportConfig.setPort(mcpPort);
        transportConfig.setBasePath("/mcp");

        mcpServer = McpServer.builder()
                .transport("websocket", transportConfig)
                .serverName("e2e-test")
                .serverVersion("1.0.0")
                .restAdapter(restConfig)
                .scanPackage("io.micromcp.server.fixture")
                .build();
        mcpServer.start();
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

    /**
     * Test WebSocket client that buffers text messages and supports waiting
     * for a response with a specific JSON-RPC id.
     */
    private static final class TestWebSocketClient extends WebSocketClient {

        private final CopyOnWriteArrayList<String> messages = new CopyOnWriteArrayList<String>();
        private final CountDownLatch openLatch = new CountDownLatch(1);
        private final AtomicReference<CountDownLatch> messageLatch =
                new AtomicReference<CountDownLatch>(new CountDownLatch(1));

        TestWebSocketClient(URI serverUri) {
            super(serverUri);
        }

        @Override
        public void onOpen(ServerHandshake handshakedata) {
            openLatch.countDown();
        }

        @Override
        public void onMessage(String message) {
            messages.add(message);
            CountDownLatch latch = messageLatch.get();
            if (latch != null) {
                latch.countDown();
            }
        }

        @Override
        public void onClose(int code, String reason, boolean remote) {
            // no-op
        }

        @Override
        public void onError(Exception ex) {
            // no-op
        }

        String awaitResponseWithId(int id, long timeout, TimeUnit unit) throws InterruptedException {
            long deadline = System.currentTimeMillis() + unit.toMillis(timeout);
            String target = "\"id\":" + id;
            while (System.currentTimeMillis() < deadline) {
                for (String message : messages) {
                    if (message.contains(target)) {
                        return message;
                    }
                }
                long remaining = deadline - System.currentTimeMillis();
                if (remaining <= 0) {
                    break;
                }
                CountDownLatch latch = new CountDownLatch(1);
                messageLatch.set(latch);
                if (latch.await(remaining, TimeUnit.MILLISECONDS)) {
                    // A new message arrived; loop to scan messages.
                } else {
                    break;
                }
            }
            // Final scan
            for (String message : messages) {
                if (message.contains(target)) {
                    return message;
                }
            }
            return null;
        }
    }
}
