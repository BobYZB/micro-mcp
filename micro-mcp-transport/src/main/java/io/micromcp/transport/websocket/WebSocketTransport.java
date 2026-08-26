package io.micromcp.transport.websocket;

import io.micromcp.core.McpException;
import io.micromcp.transport.MessageContext;
import io.micromcp.transport.MessageHandler;
import io.micromcp.transport.McpTransport;
import io.micromcp.transport.SecurityConfig;
import io.micromcp.transport.TransportConfig;
import org.java_websocket.WebSocket;
import org.java_websocket.drafts.Draft;
import org.java_websocket.exceptions.InvalidDataException;
import org.java_websocket.framing.CloseFrame;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.handshake.ServerHandshakeBuilder;
import org.java_websocket.server.WebSocketServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * WebSocket-based MCP transport using the Java-WebSocket library.
 *
 * <p>Clients connect to {@code ws://host:port<basePath>}. Each connection is
 * assigned a server-generated session id. Incoming text frames are dispatched to
 * the configured {@link MessageHandler}; non-null responses are sent back on the
 * same connection.
 *
 * <p>Security (bearer token and Origin allowlist) is enforced during the HTTP
 * upgrade handshake. Unauthorized handshakes are rejected before the WebSocket
 * connection is established.
 */
public class WebSocketTransport implements McpTransport {

    private static final Logger log = LoggerFactory.getLogger(WebSocketTransport.class);

    private final TransportConfig config;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final ConcurrentHashMap<String, WebSocket> sessions =
            new ConcurrentHashMap<String, WebSocket>();

    private volatile MessageHandler messageHandler;
    private McpWebSocketServer server;
    private ExecutorService dispatcher;

    public WebSocketTransport(TransportConfig config) {
        this.config = config;
    }

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @Override
    public void start() throws McpException {
        if (running.compareAndSet(false, true)) {
            dispatcher = Executors.newCachedThreadPool();
            final CountDownLatch startLatch = new CountDownLatch(1);
            final AtomicReference<Exception> startupError = new AtomicReference<Exception>();
            try {
                InetSocketAddress address =
                        new InetSocketAddress(config.getHost(), config.getPort());
                server = new McpWebSocketServer(address, startLatch, startupError);
                server.setReuseAddr(true);
                server.start();

                boolean started = startLatch.await(5, TimeUnit.SECONDS);
                if (!started) {
                    running.set(false);
                    shutdownDispatcher();
                    try {
                        server.stop();
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                    throw new McpException("Timed out waiting for WebSocket transport to start");
                }

                Exception error = startupError.get();
                if (error != null) {
                    running.set(false);
                    shutdownDispatcher();
                    try {
                        server.stop();
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                    throw new McpException("Failed to start WebSocket transport: "
                            + error.getMessage(), error);
                }

                log.info("WebSocketTransport started on {}:{}{}",
                        config.getHost(), config.getPort(), config.getBasePath());
            } catch (McpException e) {
                throw e;
            } catch (Exception e) {
                running.set(false);
                shutdownDispatcher();
                if (server != null) {
                    try {
                        server.stop();
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                }
                throw new McpException("Failed to start WebSocket transport: "
                        + e.getMessage(), e);
            }
        }
    }

    @Override
    public void stop() {
        if (running.compareAndSet(true, false)) {
            if (server != null) {
                try {
                    server.stop(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.warn("Interrupted while stopping WebSocket transport", e);
                }
                server = null;
            }
            for (String sessionId : new ArrayList<String>(sessions.keySet())) {
                notifySessionClosed(sessionId);
            }
            sessions.clear();
            shutdownDispatcher();
            log.info("WebSocketTransport stopped");
        }
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }

    // -------------------------------------------------------------------------
    // McpTransport
    // -------------------------------------------------------------------------

    @Override
    public void setMessageHandler(MessageHandler handler) {
        this.messageHandler = handler;
    }

    @Override
    public String getType() {
        return "websocket";
    }

    @Override
    public void sendMessage(String sessionId, String message) {
        WebSocket conn = sessions.get(sessionId);
        if (conn == null) {
            log.debug("Cannot send message to unknown session: {}", sessionId);
            return;
        }
        sendToConnection(conn, message);
    }

    @Override
    public void broadcast(String message) {
        for (WebSocket conn : sessions.values()) {
            sendToConnection(conn, message);
        }
    }

    // -------------------------------------------------------------------------
    // Internals
    // -------------------------------------------------------------------------

    private void sendToConnection(WebSocket conn, String message) {
        if (conn == null || conn.isClosed()) {
            return;
        }
        synchronized (conn) {
            try {
                conn.send(message);
            } catch (Exception e) {
                log.debug("Failed to send WebSocket message, removing session", e);
                removeSession(conn);
            }
        }
    }

    private void removeSession(WebSocket conn) {
        SessionInfo info = getSessionInfo(conn);
        if (info != null && info.sessionId != null) {
            sessions.remove(info.sessionId);
            notifySessionClosed(info.sessionId);
        }
    }

    private void notifySessionClosed(String sessionId) {
        MessageHandler handler = messageHandler;
        if (handler == null) {
            return;
        }
        try {
            handler.onSessionClosed(sessionId);
        } catch (Exception e) {
            log.warn("Error notifying session close for {}", sessionId, e);
        }
    }

    private static SessionInfo getSessionInfo(WebSocket conn) {
        Object attachment = conn.getAttachment();
        return attachment instanceof SessionInfo ? (SessionInfo) attachment : null;
    }

    private void shutdownDispatcher() {
        if (dispatcher != null) {
            dispatcher.shutdownNow();
            dispatcher = null;
        }
    }

    /**
     * Validates the HTTP upgrade handshake. Throws {@link InvalidDataException}
     * if the path is wrong or the security policy rejects the client.
     */
    private void authorizeHandshake(ClientHandshake request) throws InvalidDataException {
        String resource = request.getResourceDescriptor();
        String path = resource;
        int queryIndex = path.indexOf('?');
        if (queryIndex >= 0) {
            path = path.substring(0, queryIndex);
        }
        if (!config.getBasePath().equals(path)) {
            throw new InvalidDataException(
                    CloseFrame.POLICY_VALIDATION,
                    "Invalid path: " + resource);
        }

        SecurityConfig security = config.getSecurity();
        if (security == null || !security.isEnabled()) {
            return;
        }

        String origin = request.getFieldValue("Origin");
        if (origin != null && !origin.isEmpty()
                && !security.getAllowedOrigins().isEmpty()
                && !security.getAllowedOrigins().contains(origin)) {
            throw new InvalidDataException(
                    CloseFrame.POLICY_VALIDATION,
                    "Origin not allowed: " + origin);
        }

        String bearerToken = security.getBearerToken();
        if (bearerToken != null && !bearerToken.isEmpty()) {
            String authorization = request.getFieldValue("Authorization");
            if (!("Bearer " + bearerToken).equals(authorization)) {
                throw new InvalidDataException(
                        CloseFrame.POLICY_VALIDATION,
                        "Missing or invalid bearer token");
            }
        }
    }

    private static Map<String, String> captureHeaders(ClientHandshake request) {
        Map<String, String> headers = new HashMap<String, String>();
        Iterator<String> it = request.iterateHttpFields();
        while (it.hasNext()) {
            String name = it.next();
            String value = request.getFieldValue(name);
            if (value != null) {
                headers.put(name, value);
            }
        }
        return headers;
    }

    // -------------------------------------------------------------------------
    // Inner classes
    // -------------------------------------------------------------------------

    /**
     * Metadata stored as the attachment of each WebSocket connection.
     */
    private static final class SessionInfo {
        String sessionId;
        final Map<String, String> headers;

        SessionInfo(Map<String, String> headers) {
            this.headers = headers;
        }
    }

    /**
     * Java-WebSocket server that integrates with the transport lifecycle.
     */
    private final class McpWebSocketServer extends WebSocketServer {

        private final CountDownLatch startLatch;
        private final AtomicReference<Exception> startupError;

        McpWebSocketServer(InetSocketAddress address,
                           CountDownLatch startLatch,
                           AtomicReference<Exception> startupError) {
            super(address);
            this.startLatch = startLatch;
            this.startupError = startupError;
        }

        @Override
        public ServerHandshakeBuilder onWebsocketHandshakeReceivedAsServer(
                WebSocket conn, Draft draft, ClientHandshake request) throws InvalidDataException {
            authorizeHandshake(request);
            Map<String, String> headers = captureHeaders(request);
            conn.setAttachment(new SessionInfo(headers));
            return super.onWebsocketHandshakeReceivedAsServer(conn, draft, request);
        }

        @Override
        public void onOpen(WebSocket conn, ClientHandshake handshake) {
            SessionInfo info = getSessionInfo(conn);
            if (info == null) {
                info = new SessionInfo(new HashMap<String, String>());
                conn.setAttachment(info);
            }
            info.sessionId = UUID.randomUUID().toString();
            sessions.put(info.sessionId, conn);
            log.debug("WebSocket client connected: sessionId={}", info.sessionId);
        }

        @Override
        public void onClose(WebSocket conn, int code, String reason, boolean remote) {
            removeSession(conn);
            log.debug("WebSocket client disconnected: code={}", code);
        }

        @Override
        public void onMessage(WebSocket conn, String message) {
            if (!running.get()) {
                return;
            }
            final SessionInfo info = getSessionInfo(conn);
            if (info == null || info.sessionId == null) {
                log.warn("Received message on connection without session info");
                return;
            }
            final MessageHandler handler = messageHandler;
            if (handler == null) {
                log.debug("No message handler configured, dropping message");
                return;
            }
            final String sessionId = info.sessionId;
            final Map<String, String> headers = info.headers;
            dispatcher.submit(new Runnable() {
                @Override
                public void run() {
                    try {
                        MessageContext context = new MessageContext(
                                sessionId, message, headers, System.currentTimeMillis());
                        String response = handler.onMessage(context);
                        if (response != null && !response.isEmpty()) {
                            sendMessage(sessionId, response);
                        }
                    } catch (Exception e) {
                        log.error("Error handling WebSocket message", e);
                    }
                }
            });
        }

        @Override
        public void onError(WebSocket conn, Exception ex) {
            if (conn == null) {
                startupError.compareAndSet(null, ex);
                startLatch.countDown();
                log.error("WebSocket server startup error", ex);
            } else {
                removeSession(conn);
                log.debug("WebSocket connection error", ex);
            }
        }

        @Override
        public void onStart() {
            startLatch.countDown();
        }
    }
}
