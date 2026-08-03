package io.micromcp.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import io.micromcp.adapter.AdapterConfig;
import io.micromcp.transport.SecurityConfig;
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
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * End-to-end security integration test using streamable HTTP transport.
 * Verifies API-key authentication, role/ACL authorization, and rate limiting
 * produce JSON-RPC error codes -32001, -32002, and -32003.
 */
@SuppressWarnings("restriction")
public class SecurityEndToEndTest {

    private HttpServer mockRestServer;
    private McpServer mcpServer;
    private int restPort;
    private int mcpPort;
    private String mcpSessionId;

    @Before
    public void setUp() throws Exception {
        restPort = findFreePort();
        mcpPort = findFreePort();
        mcpSessionId = null;
        startMockRestServer();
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
    public void testMissingApiKeyReturnsAuthenticationError() throws Exception {
        startMcpServer(securityConfig(true, false, false));
        doInitialize();

        HttpResponse response = postJson(toolsListRequest(2), null);
        assertEquals(200, response.code);
        assertTrue("Expected authentication error -32001",
                response.body.contains("\"code\":-32001"));
    }

    @Test
    public void testUnauthorizedToolReturnsAuthorizationError() throws Exception {
        SecurityConfig config = securityConfig(true, false, false);
        config.setRolePermissions(rolePermissions("readonly", Arrays.asList("other:call")));
        startMcpServer(config);
        doInitialize();

        HttpResponse response = postJson(toolCallRequest(2, "users_getById", "{\"id\":\"42\"}"),
                authHeader("alice-key"));
        assertEquals(200, response.code);
        assertTrue("Expected authorization error -32002",
                response.body.contains("\"code\":-32002"));
    }

    @Test
    public void testAuthorizedToolCallSucceeds() throws Exception {
        SecurityConfig config = securityConfig(true, false, false);
        config.setRolePermissions(rolePermissions("readonly", Arrays.asList("users_getById:call")));
        startMcpServer(config);
        doInitialize();

        HttpResponse response = postJson(toolCallRequest(2, "users_getById", "{\"id\":\"42\"}"),
                authHeader("alice-key"));
        assertEquals(200, response.code);
        assertTrue("Expected user data in response", response.body.contains("Alice"));
    }

    @Test
    public void testRateLimitExceededReturnsRateLimitError() throws Exception {
        SecurityConfig config = securityConfig(true, true, false);
        config.setRateLimitMaxRequests(1);
        config.setRateLimitWindowMs(10000);
        config.setRateLimitKeyStrategy("BY_TOOL");
        startMcpServer(config);
        doInitialize();

        HttpResponse first = postJson(toolCallRequest(2, "users_getById", "{\"id\":\"42\"}"),
                authHeader("alice-key"));
        assertEquals(200, first.code);
        assertTrue("Expected user data in first response", first.body.contains("Alice"));

        HttpResponse second = postJson(toolCallRequest(3, "users_getById", "{\"id\":\"42\"}"),
                authHeader("alice-key"));
        assertEquals(200, second.code);
        assertTrue("Expected rate limit error -32003",
                second.body.contains("\"code\":-32003"));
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

    private void startMcpServer(SecurityConfig securityConfig) throws Exception {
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
                .serverName("e2e-security-test")
                .serverVersion("1.0.0")
                .restAdapter(restConfig)
                .scanPackage("io.micromcp.server.fixture")
                .securityConfig(securityConfig)
                .build();
        mcpServer.start();
    }

    private SecurityConfig securityConfig(boolean withApiKey, boolean rateLimit, boolean withAcl) {
        SecurityConfig config = new SecurityConfig();
        config.setEnabled(true);
        if (withApiKey) {
            Map<String, String> apiKeys = new HashMap<String, String>();
            apiKeys.put("alice-key", "alice");
            config.setApiKeys(apiKeys);

            Map<String, java.util.List<String>> userRoles = new HashMap<String, java.util.List<String>>();
            userRoles.put("alice", Arrays.asList("readonly"));
            config.setUserRoles(userRoles);
        }
        if (rateLimit) {
            config.setRateLimitEnabled(true);
        }
        if (withAcl) {
            Map<String, java.util.List<String>> acl = new HashMap<String, java.util.List<String>>();
            acl.put("alice", Arrays.asList("users_getById:call"));
            config.setAcl(acl);
        }
        return config;
    }

    private Map<String, java.util.List<String>> rolePermissions(String role, java.util.List<String> permissions) {
        Map<String, java.util.List<String>> map = new HashMap<String, java.util.List<String>>();
        map.put(role, permissions);
        return map;
    }

    private Map<String, String> authHeader(String apiKey) {
        Map<String, String> headers = new HashMap<String, String>();
        headers.put("Authorization", "Bearer " + apiKey);
        return headers;
    }

    private void doInitialize() throws IOException {
        Map<String, String> legacyHeaders = new HashMap<String, String>();
        legacyHeaders.put("MCP-Protocol-Version", "2025-11-25");
        HttpResponse init = postJson(initializeRequest(1), legacyHeaders);
        assertEquals(200, init.code);
        assertTrue("Expected initialize success", init.body.contains("protocolVersion"));
        mcpSessionId = init.header(StreamableHttpTransport.MCP_SESSION_ID);
        assertNotNull("Expected Mcp-Session-Id header in initialize response", mcpSessionId);

        HttpResponse notification = postJson(initializedNotification(), legacyHeaders);
        assertEquals(202, notification.code);
    }

    private HttpResponse postJson(String json, Map<String, String> extraHeaders) throws IOException {
        URL url = new URL("http://127.0.0.1:" + mcpPort + "/mcp");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
        if (mcpSessionId != null) {
            connection.setRequestProperty(StreamableHttpTransport.MCP_SESSION_ID, mcpSessionId);
        }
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
        Map<String, java.util.List<String>> responseHeaders = connection.getHeaderFields();
        connection.disconnect();
        return new HttpResponse(code, body.toString(), responseHeaders);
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

    private static final class HttpResponse {
        final int code;
        final String body;
        private final Map<String, java.util.List<String>> headers;

        HttpResponse(int code, String body, Map<String, java.util.List<String>> headers) {
            this.code = code;
            this.body = body;
            this.headers = headers;
        }

        String header(String name) {
            if (headers == null) {
                return null;
            }
            for (Map.Entry<String, java.util.List<String>> entry : headers.entrySet()) {
                if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(name)) {
                    java.util.List<String> values = entry.getValue();
                    if (values != null && !values.isEmpty()) {
                        return values.get(0);
                    }
                }
            }
            return null;
        }
    }
}
