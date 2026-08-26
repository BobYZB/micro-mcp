package io.micromcp.transport.streamablehttp;

import io.micromcp.transport.MessageContext;
import io.micromcp.transport.MessageHandler;
import io.micromcp.transport.SecurityConfig;
import io.micromcp.transport.TransportConfig;
import org.junit.After;
import org.junit.Test;

import java.io.OutputStream;
import java.net.Socket;
import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class StreamableHttpTransportTest {

    private StreamableHttpTransport transport;

    @After
    public void tearDown() {
        if (transport != null && transport.isRunning()) {
            transport.stop();
        }
    }

    @Test
    public void testStartsAndStops() throws Exception {
        transport = new StreamableHttpTransport(config(findFreePort()));
        transport.start();

        assertTrue(transport.isRunning());

        transport.stop();
        assertTrue(!transport.isRunning());
    }

    @Test
    public void testPostReturnsJsonRpcResponse() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{\"ok\":true}}";
            }
        });
        transport.start();

        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json");
        OutputStream output = connection.getOutputStream();
        output.write("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}".getBytes(StandardCharsets.UTF_8));
        output.close();

        assertEquals(200, connection.getResponseCode());
        assertEquals("application/json; charset=UTF-8", connection.getHeaderField("Content-Type"));
    }

    @Test
    public void testGetOpensSseStream() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.start();

        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("GET");

        assertEquals(200, connection.getResponseCode());
        assertEquals("text/event-stream; charset=UTF-8", connection.getHeaderField("Content-Type"));
        connection.disconnect();
    }

    @Test
    public void testBearerAuthRejectsMissingToken() throws Exception {
        int port = findFreePort();
        TransportConfig config = config(port);
        SecurityConfig security = new SecurityConfig();
        security.setEnabled(true);
        security.setBearerToken("secret");
        config.setSecurity(security);
        transport = new StreamableHttpTransport(config);
        transport.start();

        HttpURLConnection connection = postConnection(port);
        writeBody(connection);

        assertEquals(401, connection.getResponseCode());
    }

    @Test
    public void testBearerAuthAndAllowedOriginPass() throws Exception {
        int port = findFreePort();
        TransportConfig config = config(port);
        SecurityConfig security = new SecurityConfig();
        security.setEnabled(true);
        security.setBearerToken("secret");
        security.setAllowedOrigins(Collections.singletonList("https://client.example"));
        config.setSecurity(security);
        transport = new StreamableHttpTransport(config);
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}";
            }
        });
        transport.start();

        RawResponse response = rawPost(port, "https://client.example", "Bearer secret");

        assertTrue(response.statusLine.contains("200"));
        assertTrue(response.headers.toLowerCase().contains(
                "access-control-allow-origin: https://client.example"));
    }

    @Test
    public void testOriginValidationRejectsUnknownOrigin() throws Exception {
        int port = findFreePort();
        TransportConfig config = config(port);
        SecurityConfig security = new SecurityConfig();
        security.setEnabled(true);
        security.setBearerToken("secret");
        security.setAllowedOrigins(Collections.singletonList("https://client.example"));
        config.setSecurity(security);
        transport = new StreamableHttpTransport(config);
        transport.start();

        RawResponse response = rawPost(port, "https://evil.example", "Bearer secret");

        assertTrue(response.statusLine.contains("403"));
    }

    @Test
    public void modernPostReturnsProtocolVersionHeader() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}";
            }
        });
        transport.start();

        HttpURLConnection connection = postConnection(port);
        connection.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2026-07-28");
        writeBody(connection);

        assertEquals(200, connection.getResponseCode());
        assertNull("Modern responses must not include Mcp-Session-Id",
                connection.getHeaderField(StreamableHttpTransport.MCP_SESSION_ID));
        assertEquals("2026-07-28",
                connection.getHeaderField(StreamableHttpTransport.MCP_PROTOCOL_VERSION));
    }

    @Test
    public void legacyInitializeWithoutHeaderCreatesSession() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{\"protocolVersion\":\"2025-11-25\"}}";
            }
        });
        transport.start();

        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json");
        OutputStream output = connection.getOutputStream();
        output.write(("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{"
                + "\"protocolVersion\":\"2025-11-25\",\"capabilities\":{},"
                + "\"clientInfo\":{\"name\":\"test\",\"version\":\"1.0.0\"}}}"
        ).getBytes(StandardCharsets.UTF_8));
        output.close();

        assertEquals(200, connection.getResponseCode());
        assertNotNull("Legacy initialize without header must still create a session",
                connection.getHeaderField(StreamableHttpTransport.MCP_SESSION_ID));
    }

    @Test
    public void postWithoutHeader_isModernAndDoesNotReturnSessionId() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}";
            }
        });
        transport.start();

        HttpURLConnection connection = postConnection(port);
        writeBody(connection);

        assertEquals(200, connection.getResponseCode());
        assertNull("Headerless POST on streamable-http defaults to modern (stateless)",
                connection.getHeaderField(StreamableHttpTransport.MCP_SESSION_ID));
    }

    @Test
    public void postNotificationWithoutHeader_isModernAndDoesNotReturnSessionId() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return null;
            }
        });
        transport.start();

        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json");
        OutputStream output = connection.getOutputStream();
        output.write("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}".getBytes(StandardCharsets.UTF_8));
        output.close();

        assertEquals(202, connection.getResponseCode());
        assertNull("Headerless POST notification on streamable-http defaults to modern (stateless)",
                connection.getHeaderField(StreamableHttpTransport.MCP_SESSION_ID));
    }

    @Test
    public void legacyPostWithoutSessionHeader_nonInitialize_returns404() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}";
            }
        });
        transport.start();

        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2025-11-25");
        OutputStream output = connection.getOutputStream();
        output.write("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}".getBytes(StandardCharsets.UTF_8));
        output.close();

        assertEquals(404, connection.getResponseCode());
    }

    @Test
    public void legacyPostWithoutSessionHeader_returnsSessionIdHeaderOn200() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}";
            }
        });
        transport.start();

        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2025-11-25");
        OutputStream output = connection.getOutputStream();
        output.write(("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{"
                + "\"protocolVersion\":\"2025-11-25\",\"capabilities\":{},"
                + "\"clientInfo\":{\"name\":\"test\",\"version\":\"1.0.0\"}}"
                + "}").getBytes(StandardCharsets.UTF_8));
        output.close();

        assertEquals(200, connection.getResponseCode());
        assertNotNull(connection.getHeaderField(StreamableHttpTransport.MCP_SESSION_ID));
    }

    @Test
    public void legacyPostNotification_returns202WithSessionIdHeader() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                if (context.getRawMessage().contains("\"method\":\"initialize\"")) {
                    return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{\"protocolVersion\":\"2025-11-25\"}}";
                }
                return null;
            }
        });
        transport.start();

        // Obtain a session via initialize first.
        HttpURLConnection init = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        init.setRequestMethod("POST");
        init.setDoOutput(true);
        init.setRequestProperty("Content-Type", "application/json");
        init.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2025-11-25");
        OutputStream initOutput = init.getOutputStream();
        initOutput.write(("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{"
                + "\"protocolVersion\":\"2025-11-25\",\"capabilities\":{},"
                + "\"clientInfo\":{\"name\":\"test\",\"version\":\"1.0.0\"}}"
                + "}").getBytes(StandardCharsets.UTF_8));
        initOutput.close();
        assertEquals(200, init.getResponseCode());
        String sessionId = init.getHeaderField(StreamableHttpTransport.MCP_SESSION_ID);
        assertNotNull(sessionId);

        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2025-11-25");
        connection.setRequestProperty(StreamableHttpTransport.MCP_SESSION_ID, sessionId);
        OutputStream output = connection.getOutputStream();
        output.write("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}".getBytes(StandardCharsets.UTF_8));
        output.close();

        assertEquals(202, connection.getResponseCode());
    }

    @Test
    public void postWithUnknownSessionId_returns404() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}";
            }
        });
        transport.start();

        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2025-11-25");
        connection.setRequestProperty(StreamableHttpTransport.MCP_SESSION_ID, "unknown-session");
        OutputStream output = connection.getOutputStream();
        output.write("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}".getBytes(StandardCharsets.UTF_8));
        output.close();

        assertEquals(404, connection.getResponseCode());
    }

    @Test
    public void postWithIssuedSessionId_succeeds() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}";
            }
        });
        transport.start();

        HttpURLConnection first = postConnection(port);
        first.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2025-11-25");
        writeInitializeBody(first);
        assertEquals(200, first.getResponseCode());
        String sessionId = first.getHeaderField(StreamableHttpTransport.MCP_SESSION_ID);
        assertNotNull(sessionId);

        HttpURLConnection second = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        second.setRequestMethod("POST");
        second.setDoOutput(true);
        second.setRequestProperty("Content-Type", "application/json");
        second.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2025-11-25");
        second.setRequestProperty(StreamableHttpTransport.MCP_SESSION_ID, sessionId);
        OutputStream output = second.getOutputStream();
        output.write("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}".getBytes(StandardCharsets.UTF_8));
        output.close();

        assertEquals(200, second.getResponseCode());
    }

    @Test
    public void deleteWithValidSession_terminatesSession() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}";
            }
        });
        transport.start();

        HttpURLConnection post = postConnection(port);
        post.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2025-11-25");
        writeInitializeBody(post);
        assertEquals(200, post.getResponseCode());
        String sessionId = post.getHeaderField(StreamableHttpTransport.MCP_SESSION_ID);

        HttpURLConnection delete = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        delete.setRequestMethod("DELETE");
        delete.setRequestProperty(StreamableHttpTransport.MCP_SESSION_ID, sessionId);
        assertEquals(200, delete.getResponseCode());

        HttpURLConnection reuse = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        reuse.setRequestMethod("POST");
        reuse.setDoOutput(true);
        reuse.setRequestProperty("Content-Type", "application/json");
        reuse.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2025-11-25");
        reuse.setRequestProperty(StreamableHttpTransport.MCP_SESSION_ID, sessionId);
        OutputStream output = reuse.getOutputStream();
        output.write("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}".getBytes(StandardCharsets.UTF_8));
        output.close();

        assertEquals(404, reuse.getResponseCode());
    }

    @Test
    public void deleteWithUnknownSession_returns404() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.start();

        HttpURLConnection delete = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        delete.setRequestMethod("DELETE");
        delete.setRequestProperty(StreamableHttpTransport.MCP_SESSION_ID, "unknown-session");
        assertEquals(404, delete.getResponseCode());
    }

    @Test
    public void deleteWithoutSessionHeader_returns400() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.start();

        HttpURLConnection delete = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        delete.setRequestMethod("DELETE");
        assertEquals(400, delete.getResponseCode());
    }

    @Test
    public void delete_invokesOnSessionClosedCallback() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        final java.util.List<String> closed = new java.util.ArrayList<String>();
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}";
            }

            @Override
            public void onSessionClosed(String sessionId) {
                closed.add(sessionId);
            }
        });
        transport.start();

        HttpURLConnection post = postConnection(port);
        post.setRequestProperty("MCP-Protocol-Version", "2025-11-25");
        writeInitializeBody(post);
        assertEquals(200, post.getResponseCode());
        String sessionId = post.getHeaderField(StreamableHttpTransport.MCP_SESSION_ID);

        HttpURLConnection delete = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        delete.setRequestMethod("DELETE");
        delete.setRequestProperty(StreamableHttpTransport.MCP_SESSION_ID, sessionId);
        assertEquals(200, delete.getResponseCode());

        assertEquals(1, closed.size());
        assertEquals(sessionId, closed.get(0));
    }

    @Test
    public void getDisconnect_notifiesSessionClosedAndRemovesSession() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        final java.util.List<String> closed = new java.util.ArrayList<String>();
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return null;
            }

            @Override
            public void onSessionClosed(String sessionId) {
                closed.add(sessionId);
            }
        });
        transport.start();

        HttpURLConnection get = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        get.setRequestMethod("GET");
        get.setConnectTimeout(2000);
        get.setReadTimeout(1000);
        assertEquals(200, get.getResponseCode());
        String sessionId = get.getHeaderField(StreamableHttpTransport.MCP_SESSION_ID);
        assertNotNull(sessionId);

        // Disconnect the SSE stream.
        get.disconnect();

        // Wait for the keep-alive loop to detect the disconnect and clean up.
        long deadline = System.currentTimeMillis() + 3000;
        while (closed.isEmpty() && System.currentTimeMillis() < deadline) {
            Thread.sleep(100);
        }
        assertEquals("onSessionClosed should be invoked after GET disconnect",
                1, closed.size());
        assertEquals(sessionId, closed.get(0));

        // After disconnect the session is gone, so a legacy POST reusing it fails.
        HttpURLConnection post = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        post.setRequestMethod("POST");
        post.setDoOutput(true);
        post.setRequestProperty("Content-Type", "application/json");
        post.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2025-11-25");
        post.setRequestProperty(StreamableHttpTransport.MCP_SESSION_ID, sessionId);
        OutputStream output = post.getOutputStream();
        output.write("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}".getBytes(StandardCharsets.UTF_8));
        output.close();

        assertEquals(404, post.getResponseCode());
    }

    @Test
    public void getWithUnknownSessionId_returns404() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.start();

        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("GET");
        connection.setRequestProperty(StreamableHttpTransport.MCP_SESSION_ID, "unknown-session");

        assertEquals(404, connection.getResponseCode());
    }

    private TransportConfig config(int port) {
        TransportConfig config = new TransportConfig();
        config.setType("streamable-http");
        config.setHost("127.0.0.1");
        config.setPort(port);
        config.setBasePath("/mcp");
        return config;
    }

    private HttpURLConnection postConnection(int port) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json");
        return connection;
    }

    private void writeBody(HttpURLConnection connection) throws Exception {
        OutputStream output = connection.getOutputStream();
        output.write("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}".getBytes(StandardCharsets.UTF_8));
        output.close();
    }

    private void writeInitializeBody(HttpURLConnection connection) throws Exception {
        OutputStream output = connection.getOutputStream();
        output.write(("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{"
                + "\"protocolVersion\":\"2025-11-25\",\"capabilities\":{},"
                + "\"clientInfo\":{\"name\":\"test\",\"version\":\"1.0.0\"}}"
                + "}").getBytes(StandardCharsets.UTF_8));
        output.close();
    }

    private RawResponse rawPost(int port, String origin, String authorization) throws Exception {
        String body = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}";
        Socket socket = new Socket("127.0.0.1", port);
        try {
            OutputStream output = socket.getOutputStream();
            String request = "POST /mcp HTTP/1.1\r\n"
                    + "Host: 127.0.0.1:" + port + "\r\n"
                    + "Content-Type: application/json\r\n"
                    + "Content-Length: " + body.getBytes(StandardCharsets.UTF_8).length + "\r\n"
                    + "Origin: " + origin + "\r\n"
                    + "Authorization: " + authorization + "\r\n"
                    + "Connection: close\r\n"
                    + "\r\n"
                    + body;
            output.write(request.getBytes(StandardCharsets.UTF_8));
            output.flush();

            byte[] buffer = new byte[4096];
            int read = socket.getInputStream().read(buffer);
            String response = read > 0 ? new String(buffer, 0, read, StandardCharsets.UTF_8) : "";
            String[] parts = response.split("\\r?\\n", 2);
            return new RawResponse(parts.length > 0 ? parts[0] : "", response);
        } finally {
            socket.close();
        }
    }

    private static final class RawResponse {
        private final String statusLine;
        private final String headers;

        private RawResponse(String statusLine, String headers) {
            this.statusLine = statusLine;
            this.headers = headers;
        }
    }

    private int findFreePort() throws Exception {
        ServerSocket socket = new ServerSocket(0);
        try {
            return socket.getLocalPort();
        } finally {
            socket.close();
        }
    }
}
