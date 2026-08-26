package io.micromcp.transport.sse;

import io.micromcp.transport.MessageContext;
import io.micromcp.transport.MessageHandler;
import io.micromcp.transport.TransportConfig;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.URL;
import java.net.URL;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for SseTransport — SSE-based MCP transport using JDK HttpServer.
 *
 * Each test allocates a fresh random port to avoid conflicts.
 */
public class SseTransportTest {

    private SseTransport transport;
    private int port;

    @Before
    public void setUp() throws Exception {
        port = findFreePort();
        TransportConfig config = new TransportConfig();
        config.setPort(port);
        config.setHost("127.0.0.1");
        config.setBasePath("/mcp");
        transport = new SseTransport(config);
    }

    @After
    public void tearDown() {
        if (transport.isRunning()) {
            transport.stop();
        }
    }

    // --- Lifecycle ---

    @Test
    public void testIsNotRunningBeforeStart() {
        assertFalse(transport.isRunning());
    }

    @Test
    public void testIsRunningAfterStart() throws Exception {
        transport.start();

        assertTrue(transport.isRunning());
    }

    @Test
    public void testIsNotRunningAfterStop() throws Exception {
        transport.start();
        transport.stop();

        assertFalse(transport.isRunning());
    }

    @Test
    public void testGetTypeReturnsSse() {
        assertEquals("sse", transport.getType());
    }

    @Test
    public void testStartTwiceIsIdempotent() throws Exception {
        transport.start();
        transport.start(); // second call should not throw

        assertTrue(transport.isRunning());
    }

    @Test
    public void testStopWithoutStartDoesNotThrow() {
        transport.stop(); // must not throw
        assertFalse(transport.isRunning());
    }

    // --- SSE endpoint (GET /mcp/sse) ---

    @Test
    public void testSseEndpointReturnsTextEventStream() throws Exception {
        transport.start();

        HttpURLConnection conn = openConnection("GET", "/mcp/sse");
        conn.setConnectTimeout(2000);
        conn.connect();

        assertEquals(200, conn.getResponseCode());
        String contentType = conn.getHeaderField("Content-Type");
        assertNotNull(contentType);
        assertTrue("Expected text/event-stream, got: " + contentType,
                contentType.contains("text/event-stream"));

        conn.disconnect();
    }

    @Test
    public void testSseEndpointSendsEndpointEvent() throws Exception {
        transport.start();

        HttpURLConnection conn = openConnection("GET", "/mcp/sse");
        conn.setConnectTimeout(2000);
        conn.connect();

        // Read the first SSE event — should be "event: endpoint"
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream()));
        StringBuilder firstEvent = new StringBuilder();
        String line;
        int lineCount = 0;
        while ((line = reader.readLine()) != null && lineCount < 4) {
            firstEvent.append(line).append("\n");
            lineCount++;
            if (line.isEmpty()) break; // blank line = end of SSE event
        }

        String eventText = firstEvent.toString();
        assertTrue("Expected 'event: endpoint' in first SSE event, got: " + eventText,
                eventText.contains("endpoint"));

        conn.disconnect();
    }

    @Test
    public void testSseDisconnectNotifiesSessionClosed() throws Exception {
        final CountDownLatch closedLatch = new CountDownLatch(1);
        final AtomicReference<String> closedSessionId = new AtomicReference<String>();

        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return null;
            }

            @Override
            public void onSessionClosed(String sessionId) {
                closedSessionId.set(sessionId);
                closedLatch.countDown();
            }
        });
        transport.start();

        HttpURLConnection conn = openConnection("GET", "/mcp/sse");
        conn.setConnectTimeout(2000);
        conn.connect();

        // Read the endpoint event to obtain the assigned session id.
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream()));
        String postUrl = null;
        String line;
        int lineCount = 0;
        while ((line = reader.readLine()) != null && lineCount < 10) {
            lineCount++;
            if (line.startsWith("data:")) {
                postUrl = line.substring(5).trim();
            }
            if (line.isEmpty()) {
                break;
            }
        }
        assertNotNull("Expected endpoint event with post URL", postUrl);
        String expectedSessionId = extractQueryParam(new URL(postUrl).getQuery(), "sessionId");
        assertNotNull("Expected sessionId in endpoint URL", expectedSessionId);

        // Disconnect the client; the transport should eventually clean up the session.
        conn.disconnect();

        assertTrue("onSessionClosed was not invoked within timeout",
                closedLatch.await(3, TimeUnit.SECONDS));
        assertEquals(expectedSessionId, closedSessionId.get());
    }

    private String extractQueryParam(String query, String key) {
        if (query == null || query.isEmpty()) {
            return null;
        }
        for (String param : query.split("&")) {
            String[] kv = param.split("=", 2);
            if (kv.length == 2 && key.equals(kv[0])) {
                return kv[1];
            }
        }
        return null;
    }

    // --- POST /mcp/messages endpoint ---

    @Test
    public void testPostMessagesEndpointReturns202WithoutMessageHandler() throws Exception {
        transport.start();

        // Establish an SSE session to obtain a valid session id / post URL.
        HttpURLConnection sseConn = openConnection("GET", "/mcp/sse");
        sseConn.setConnectTimeout(2000);
        sseConn.connect();

        BufferedReader sseReader = new BufferedReader(
                new InputStreamReader(sseConn.getInputStream()));
        String postUrl = null;
        String line;
        int lineCount = 0;
        while ((line = sseReader.readLine()) != null && lineCount < 10) {
            lineCount++;
            if (line.startsWith("data:")) {
                postUrl = line.substring(5).trim();
            }
            if (line.isEmpty()) break;
        }
        assertNotNull("Expected endpoint event with post URL", postUrl);

        // POST to the assigned messages endpoint — server should still accept
        HttpURLConnection conn = (HttpURLConnection) new URL(postUrl).openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json");
        byte[] body = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}".getBytes("UTF-8");
        conn.setRequestProperty("Content-Length", String.valueOf(body.length));
        try (OutputStream os = conn.getOutputStream()) {
            os.write(body);
        }

        int code = conn.getResponseCode();
        assertTrue("Expected 2xx response, got: " + code, code >= 200 && code < 300);
        conn.disconnect();
        sseConn.disconnect();
    }

    @Test
    public void testPostMessagesDeliveredToMessageHandler() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<String> receivedMessage = new AtomicReference<String>();

        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                receivedMessage.set(context.getRawMessage());
                latch.countDown();
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}";
            }
        });
        transport.start();

        // First: establish SSE session to get a sessionId
        HttpURLConnection sseConn = openConnection("GET", "/mcp/sse");
        sseConn.setConnectTimeout(2000);
        sseConn.connect();

        // Read endpoint event to get the sessionId / post URL
        BufferedReader sseReader = new BufferedReader(
                new InputStreamReader(sseConn.getInputStream()));
        String postUrl = null;
        String line;
        int lineCount = 0;
        while ((line = sseReader.readLine()) != null && lineCount < 10) {
            lineCount++;
            if (line.startsWith("data:")) {
                postUrl = line.substring(5).trim();
            }
            if (line.isEmpty()) break;
        }
        assertNotNull("Expected data line with post URL in SSE event", postUrl);

        // POST to the messages endpoint with sessionId
        String jsonBody = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}";
        URL url = new URL(postUrl);
        HttpURLConnection postConn = (HttpURLConnection) url.openConnection();
        postConn.setRequestMethod("POST");
        postConn.setDoOutput(true);
        postConn.setRequestProperty("Content-Type", "application/json");
        byte[] bodyBytes = jsonBody.getBytes("UTF-8");
        postConn.setRequestProperty("Content-Length", String.valueOf(bodyBytes.length));
        try (OutputStream os = postConn.getOutputStream()) {
            os.write(bodyBytes);
        }
        postConn.getResponseCode(); // trigger the request

        boolean delivered = latch.await(3, TimeUnit.SECONDS);
        assertTrue("Message handler was not called within timeout", delivered);
        assertEquals(jsonBody, receivedMessage.get());

        postConn.disconnect();
        sseConn.disconnect();
    }

    @Test
    public void testPostMessagesToUnknownSessionReturns404() throws Exception {
        transport.start();

        String jsonBody = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}";
        URL url = new URL("http://127.0.0.1:" + port + "/mcp/messages?sessionId=unknown-session");
        HttpURLConnection postConn = (HttpURLConnection) url.openConnection();
        postConn.setRequestMethod("POST");
        postConn.setDoOutput(true);
        postConn.setRequestProperty("Content-Type", "application/json");
        byte[] bodyBytes = jsonBody.getBytes("UTF-8");
        postConn.setRequestProperty("Content-Length", String.valueOf(bodyBytes.length));
        try (OutputStream os = postConn.getOutputStream()) {
            os.write(bodyBytes);
        }

        assertEquals(404, postConn.getResponseCode());
        postConn.disconnect();
    }

    @Test
    public void testMessageHandlerResponseSentBackViaSse() throws Exception {
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{\"pong\":true}}";
            }
        });
        transport.start();

        // Establish SSE session
        HttpURLConnection sseConn = openConnection("GET", "/mcp/sse");
        sseConn.setConnectTimeout(2000);
        sseConn.connect();

        BufferedReader sseReader = new BufferedReader(
                new InputStreamReader(sseConn.getInputStream()));
        String postUrl = null;
        String line;
        int lineCount = 0;
        while ((line = sseReader.readLine()) != null && lineCount < 10) {
            lineCount++;
            if (line.startsWith("data:")) {
                postUrl = line.substring(5).trim();
            }
            if (line.isEmpty()) break;
        }
        assertNotNull(postUrl);

        // POST a message
        String jsonBody = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}";
        URL url = new URL(postUrl);
        HttpURLConnection postConn = (HttpURLConnection) url.openConnection();
        postConn.setRequestMethod("POST");
        postConn.setDoOutput(true);
        postConn.setRequestProperty("Content-Type", "application/json");
        byte[] bodyBytes = jsonBody.getBytes("UTF-8");
        postConn.setRequestProperty("Content-Length", String.valueOf(bodyBytes.length));
        try (OutputStream os = postConn.getOutputStream()) {
            os.write(bodyBytes);
        }
        postConn.getResponseCode();

        // Now read the response from SSE stream (next event after endpoint)
        StringBuilder responseEvent = new StringBuilder();
        lineCount = 0;
        while ((line = sseReader.readLine()) != null && lineCount < 10) {
            lineCount++;
            responseEvent.append(line).append("\n");
            if (line.isEmpty()) break;
        }

        String sseEvent = responseEvent.toString();
        assertTrue("Expected response to appear in SSE stream, got: " + sseEvent,
                sseEvent.contains("pong") || sseEvent.contains("message"));

        postConn.disconnect();
        sseConn.disconnect();
    }

    // --- sendMessage ---

    @Test
    public void testSendMessageToUnknownSessionDoesNotThrow() throws Exception {
        transport.start();

        // Should silently ignore unknown session
        transport.sendMessage("unknown-session-id", "{\"jsonrpc\":\"2.0\",\"result\":{}}");
    }

    // --- broadcast ---

    @Test
    public void testBroadcastWithNoSessionsDoesNotThrow() throws Exception {
        transport.start();

        transport.broadcast("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/ping\"}");
    }

    // --- setMessageHandler ---

    @Test
    public void testSetMessageHandlerBeforeStart() {
        // Must be possible to set handler before starting
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{}";
            }
        });
        // No exception expected
    }

    // --- Unknown path returns 404 ---

    @Test
    public void testUnknownPathReturns404() throws Exception {
        transport.start();

        HttpURLConnection conn = openConnection("GET", "/mcp/unknown");
        conn.setConnectTimeout(2000);

        assertEquals(404, conn.getResponseCode());
        conn.disconnect();
    }

    // --- Helpers ---

    private HttpURLConnection openConnection(String method, String path) throws IOException {
        URL url = new URL("http://127.0.0.1:" + port + path);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setReadTimeout(3000);
        return conn;
    }

    private static int findFreePort() throws IOException {
        try (ServerSocket s = new ServerSocket(0)) {
            return s.getLocalPort();
        }
    }
}
