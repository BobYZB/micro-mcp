package io.micromcp.transport.websocket;

import io.micromcp.transport.MessageContext;
import io.micromcp.transport.MessageHandler;
import io.micromcp.transport.SecurityConfig;
import io.micromcp.transport.TransportConfig;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.net.ServerSocket;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for {@link WebSocketTransport}.
 *
 * Each test allocates a fresh random port to avoid conflicts.
 */
public class WebSocketTransportTest {

    private WebSocketTransport transport;
    private int port;

    @Before
    public void setUp() throws Exception {
        port = findFreePort();
        TransportConfig config = new TransportConfig();
        config.setPort(port);
        config.setHost("127.0.0.1");
        config.setBasePath("/mcp");
        transport = new WebSocketTransport(config);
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
    public void testGetTypeReturnsWebSocket() {
        assertEquals("websocket", transport.getType());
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

    // --- Message round-trip ---

    @Test
    public void testMessageDeliveredToHandlerAndResponseSentBack() throws Exception {
        final String request = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}";
        final String response = "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{\"pong\":true}}";
        final AtomicReference<String> receivedMessage = new AtomicReference<String>();
        final CountDownLatch handlerLatch = new CountDownLatch(1);

        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                receivedMessage.set(context.getRawMessage());
                handlerLatch.countDown();
                return response;
            }
        });
        transport.start();

        TestClient client = new TestClient(serverUri("/mcp"));
        assertTrue("Client should connect", client.connectBlocking(3, TimeUnit.SECONDS));

        client.send(request);

        boolean handlerCalled = handlerLatch.await(3, TimeUnit.SECONDS);
        assertTrue("Message handler was not called within timeout", handlerCalled);
        assertEquals(request, receivedMessage.get());

        boolean responseReceived = client.awaitMessage(3, TimeUnit.SECONDS);
        assertTrue("Response was not received within timeout", responseReceived);
        assertEquals(response, client.getMessages().get(0));

        client.close();
    }

    @Test
    public void testNotificationReturnsNoResponse() throws Exception {
        final CountDownLatch handlerLatch = new CountDownLatch(1);

        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                handlerLatch.countDown();
                return null; // notification
            }
        });
        transport.start();

        TestClient client = new TestClient(serverUri("/mcp"));
        assertTrue(client.connectBlocking(3, TimeUnit.SECONDS));

        client.send("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}");

        assertTrue(handlerLatch.await(3, TimeUnit.SECONDS));
        assertEquals("No response should be sent for a notification",
                0, client.getMessages().size());

        client.close();
    }

    // --- Session model ---

    @Test
    public void testMultipleClientsHaveDifferentSessionIds() throws Exception {
        final CopyOnWriteArrayList<String> sessionIds = new CopyOnWriteArrayList<String>();
        final CountDownLatch latch = new CountDownLatch(2);

        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                sessionIds.add(context.getSessionId());
                latch.countDown();
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}";
            }
        });
        transport.start();

        TestClient client1 = new TestClient(serverUri("/mcp"));
        TestClient client2 = new TestClient(serverUri("/mcp"));
        assertTrue(client1.connectBlocking(3, TimeUnit.SECONDS));
        assertTrue(client2.connectBlocking(3, TimeUnit.SECONDS));

        client1.send("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}");
        client2.send("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}");

        assertTrue(latch.await(3, TimeUnit.SECONDS));
        assertEquals(2, sessionIds.size());
        assertNotEquals("Each client should receive a distinct sessionId",
                sessionIds.get(0), sessionIds.get(1));

        client1.close();
        client2.close();
    }

    @Test
    public void testClientCloseNotifiesSessionClosed() throws Exception {
        final AtomicReference<String> sessionId = new AtomicReference<String>();
        final AtomicReference<String> closedSessionId = new AtomicReference<String>();
        final CountDownLatch handlerLatch = new CountDownLatch(1);
        final CountDownLatch closedLatch = new CountDownLatch(1);

        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                sessionId.set(context.getSessionId());
                handlerLatch.countDown();
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}";
            }

            @Override
            public void onSessionClosed(String sessionId) {
                closedSessionId.set(sessionId);
                closedLatch.countDown();
            }
        });
        transport.start();

        TestClient client = new TestClient(serverUri("/mcp"));
        assertTrue("Client should connect", client.connectBlocking(3, TimeUnit.SECONDS));

        client.send("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}");
        assertTrue(handlerLatch.await(3, TimeUnit.SECONDS));
        assertNotNull(sessionId.get());

        client.close();

        assertTrue("onSessionClosed was not invoked within timeout",
                closedLatch.await(3, TimeUnit.SECONDS));
        assertEquals(sessionId.get(), closedSessionId.get());
    }

    @Test
    public void testSendMessageToUnknownSessionDoesNotThrow() throws Exception {
        transport.start();

        transport.sendMessage("unknown-session-id", "{\"jsonrpc\":\"2.0\",\"result\":{}}");
    }

    @Test
    public void testBroadcastWithNoSessionsDoesNotThrow() throws Exception {
        transport.start();

        transport.broadcast("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/ping\"}");
    }

    @Test
    public void testBroadcastDeliversToAllConnectedClients() throws Exception {
        final String broadcast = "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/ping\"}";
        transport.start();

        TestClient client1 = new TestClient(serverUri("/mcp"));
        TestClient client2 = new TestClient(serverUri("/mcp"));
        assertTrue(client1.connectBlocking(3, TimeUnit.SECONDS));
        assertTrue(client2.connectBlocking(3, TimeUnit.SECONDS));

        transport.broadcast(broadcast);

        assertTrue(client1.awaitMessage(3, TimeUnit.SECONDS));
        assertTrue(client2.awaitMessage(3, TimeUnit.SECONDS));
        assertEquals(broadcast, client1.getMessages().get(0));
        assertEquals(broadcast, client2.getMessages().get(0));

        client1.close();
        client2.close();
    }

    // --- setMessageHandler ---

    @Test
    public void testSetMessageHandlerBeforeStart() {
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{}";
            }
        });
        // No exception expected
    }

    // --- Path enforcement ---

    @Test
    public void testConnectionToWrongPathIsRejected() throws Exception {
        transport.start();

        TestClient client = new TestClient(serverUri("/other"));
        boolean connected = client.connectBlocking(3, TimeUnit.SECONDS);
        assertFalse("Connection to wrong path should be rejected", connected);
        assertFalse(client.isOpen());
    }

    // --- Security ---

    @Test
    public void testMissingBearerTokenIsRejected() throws Exception {
        SecurityConfig security = new SecurityConfig();
        security.setEnabled(true);
        security.setBearerToken("secret-token");
        int securedPort = findFreePort();
        TransportConfig config = transportConfigWithSecurity(security, securedPort);
        WebSocketTransport securedTransport = new WebSocketTransport(config);
        securedTransport.start();
        try {
            TestClient client = new TestClient(serverUri(securedPort, "/mcp"));
            boolean connected = client.connectBlocking(3, TimeUnit.SECONDS);
            assertFalse("Client without bearer token should be rejected", connected);
            assertFalse(client.isOpen());
        } finally {
            securedTransport.stop();
        }
    }

    @Test
    public void testValidBearerTokenIsAccepted() throws Exception {
        SecurityConfig security = new SecurityConfig();
        security.setEnabled(true);
        security.setBearerToken("secret-token");
        int securedPort = findFreePort();
        TransportConfig config = transportConfigWithSecurity(security, securedPort);
        WebSocketTransport securedTransport = new WebSocketTransport(config);
        securedTransport.start();
        try {
            TestClient client = new TestClient(serverUri(securedPort, "/mcp"));
            client.addHeader("Authorization", "Bearer secret-token");
            assertTrue(client.connectBlocking(3, TimeUnit.SECONDS));
            assertTrue(client.isOpen());
            client.close();
        } finally {
            securedTransport.stop();
        }
    }

    @Test
    public void testWrongOriginIsRejected() throws Exception {
        List<String> origins = new ArrayList<String>();
        origins.add("http://allowed.example.com");
        SecurityConfig security = new SecurityConfig();
        security.setEnabled(true);
        security.setAllowedOrigins(origins);
        int securedPort = findFreePort();
        TransportConfig config = transportConfigWithSecurity(security, securedPort);
        WebSocketTransport securedTransport = new WebSocketTransport(config);
        securedTransport.start();
        try {
            TestClient client = new TestClient(serverUri(securedPort, "/mcp"));
            client.addHeader("Origin", "http://evil.example.com");
            boolean connected = client.connectBlocking(3, TimeUnit.SECONDS);
            assertFalse("Client with disallowed Origin should be rejected", connected);
            assertFalse(client.isOpen());
        } finally {
            securedTransport.stop();
        }
    }

    @Test
    public void testMissingOriginIsAllowedWhenListConfigured() throws Exception {
        List<String> origins = new ArrayList<String>();
        origins.add("http://allowed.example.com");
        SecurityConfig security = new SecurityConfig();
        security.setEnabled(true);
        security.setAllowedOrigins(origins);
        int securedPort = findFreePort();
        TransportConfig config = transportConfigWithSecurity(security, securedPort);
        WebSocketTransport securedTransport = new WebSocketTransport(config);
        securedTransport.start();
        try {
            TestClient client = new TestClient(serverUri(securedPort, "/mcp"));
            assertTrue("Non-browser client without Origin header should be allowed",
                    client.connectBlocking(3, TimeUnit.SECONDS));
            assertTrue(client.isOpen());
            client.close();
        } finally {
            securedTransport.stop();
        }
    }

    // --- Helpers ---

    private TransportConfig transportConfigWithSecurity(SecurityConfig security, int targetPort) {
        TransportConfig config = new TransportConfig();
        config.setPort(targetPort);
        config.setHost("127.0.0.1");
        config.setBasePath("/mcp");
        config.setSecurity(security);
        return config;
    }

    private URI serverUri(String path) throws Exception {
        return serverUri(port, path);
    }

    private URI serverUri(int targetPort, String path) throws Exception {
        return new URI("ws://127.0.0.1:" + targetPort + path);
    }

    private static int findFreePort() throws Exception {
        try (ServerSocket s = new ServerSocket(0)) {
            return s.getLocalPort();
        }
    }

    /**
     * Test WebSocket client that collects received text messages and exposes
     * latches for synchronous test waiting.
     */
    private static final class TestClient extends WebSocketClient {

        private final List<String> messages = new CopyOnWriteArrayList<String>();
        private final AtomicReference<CountDownLatch> messageLatch =
                new AtomicReference<CountDownLatch>(new CountDownLatch(1));
        private final CountDownLatch openLatch = new CountDownLatch(1);

        TestClient(URI serverUri) {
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

        List<String> getMessages() {
            return messages;
        }

        boolean awaitOpen(long timeout, TimeUnit unit) throws InterruptedException {
            return openLatch.await(timeout, unit);
        }

        boolean awaitMessage(long timeout, TimeUnit unit) throws InterruptedException {
            CountDownLatch latch = messageLatch.get();
            boolean received = latch.await(timeout, unit);
            if (received) {
                messageLatch.set(new CountDownLatch(1));
            }
            return received;
        }
    }
}
