package io.micromcp.transport.streamablehttp;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import io.micromcp.core.McpException;
import io.micromcp.core.ProtocolEra;
import io.micromcp.core.ProtocolVersion;
import io.micromcp.transport.McpTransport;
import io.micromcp.transport.MessageContext;
import io.micromcp.transport.MessageHandler;
import io.micromcp.transport.TransportConfig;
import io.micromcp.transport.http.HttpSecurity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Streamable HTTP transport for MCP.
 *
 * <p>Supports both the legacy (stateful, session-based) model and the modern
 * (stateless) model on the same endpoint:
 * <ul>
 *   <li>{@code POST <basePath>} accepts JSON-RPC messages and returns a JSON response.</li>
 *   <li>{@code GET <basePath>} opens an SSE stream for server-initiated messages (legacy only in MVP).</li>
 *   <li>{@code DELETE <basePath>} terminates the session (legacy only in MVP).</li>
 * </ul>
 *
 * <p>Era detection rules:
 * <ul>
 *   <li>POST without {@code MCP-Protocol-Version} defaults to modern (stateless).</li>
 *   <li>POST with {@code MCP-Protocol-Version: 2026-07-28} (or later) is modern.</li>
 *   <li>POST with {@code MCP-Protocol-Version: 2025-11-25} (or earlier) is legacy.</li>
 *   <li>GET/DELETE without the header remain legacy for backwards compatibility.</li>
 * </ul>
 */
@SuppressWarnings("restriction")
public class StreamableHttpTransport implements McpTransport {

    public static final String MCP_SESSION_ID = "Mcp-Session-Id";
    public static final String MCP_PROTOCOL_VERSION = ProtocolVersion.HEADER_NAME;

    private static final Logger log = LoggerFactory.getLogger(StreamableHttpTransport.class);

    private final TransportConfig config;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final ConcurrentHashMap<String, Session> activeSessions =
            new ConcurrentHashMap<String, Session>();

    private MessageHandler messageHandler;
    private HttpServer httpServer;

    public StreamableHttpTransport(TransportConfig config) {
        this.config = config;
    }

    @Override
    public void start() throws McpException {
        if (running.compareAndSet(false, true)) {
            try {
                InetSocketAddress address = new InetSocketAddress(config.getHost(), config.getPort());
                httpServer = HttpServer.create(address, 0);
                httpServer.setExecutor(Executors.newCachedThreadPool());
                httpServer.createContext(config.getBasePath(), new StreamableHandler());
                httpServer.start();
                log.info("StreamableHttpTransport started on {}:{}{}",
                        config.getHost(), config.getPort(), config.getBasePath());
            } catch (IOException e) {
                running.set(false);
                throw new McpException("Failed to start Streamable HTTP transport: " + e.getMessage(), e);
            }
        }
    }

    @Override
    public void stop() {
        if (running.compareAndSet(true, false)) {
            if (httpServer != null) {
                httpServer.stop(0);
                httpServer = null;
            }
            notifySessionClosed(new ArrayList<String>(activeSessions.keySet()));
            activeSessions.clear();
            log.info("StreamableHttpTransport stopped");
        }
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }

    @Override
    public void setMessageHandler(MessageHandler handler) {
        this.messageHandler = handler;
    }

    @Override
    public void sendMessage(String sessionId, String message) {
        Session session = activeSessions.get(sessionId);
        if (session != null && session.writer != null) {
            writeSseEvent(session.writer, "message", message);
        }
    }

    @Override
    public void broadcast(String message) {
        for (Map.Entry<String, Session> entry : activeSessions.entrySet()) {
            Session session = entry.getValue();
            if (session != null && session.writer != null) {
                writeSseEvent(session.writer, "message", message);
            }
        }
    }

    @Override
    public String getType() {
        return "streamable-http";
    }

    private void notifySessionClosed(List<String> sessionIds) {
        if (messageHandler == null) {
            return;
        }
        for (String sessionId : sessionIds) {
            try {
                messageHandler.onSessionClosed(sessionId);
            } catch (Exception e) {
                log.warn("Error notifying session close for {}", sessionId, e);
            }
        }
    }

    private final class StreamableHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpSecurity.handleOptions(exchange, config) || !HttpSecurity.authorize(exchange, config)) {
                return;
            }
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                handlePost(exchange);
                return;
            }
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleGet(exchange);
                return;
            }
            if ("DELETE".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleDelete(exchange);
                return;
            }
            exchange.sendResponseHeaders(405, -1);
        }
    }

    private void handlePost(HttpExchange exchange) throws IOException {
        String body = readBody(exchange);
        boolean modern = isModernPost(exchange, body);
        String sessionId;
        if (modern) {
            sessionId = null;
        } else {
            sessionId = ensureOrValidateSession(exchange, isInitializeRequest(body));
            if (sessionId == null) {
                return;
            }
        }

        Map<String, String> headers = extractHeaders(exchange);
        String response = messageHandler != null
                ? messageHandler.onMessage(new MessageContext(sessionId, body, headers,
                        System.currentTimeMillis(), getType()))
                : null;

        if (!modern) {
            exchange.getResponseHeaders().set(MCP_SESSION_ID, sessionId);
        } else {
            setModernProtocolVersionHeader(exchange);
        }
        if (response == null || response.isEmpty()) {
            exchange.sendResponseHeaders(202, -1);
            return;
        }

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(200, bytes.length);
        OutputStream output = exchange.getResponseBody();
        try {
            output.write(bytes);
        } finally {
            output.close();
        }
    }

    /**
     * Resolves the session for a legacy request.
     *
     * <ul>
     *   <li>No header and {@code allowCreate} is true → create a new session.</li>
     *   <li>No header and {@code allowCreate} is false → send 404 and return null.</li>
     *   <li>Known header → return the session id.</li>
     *   <li>Unknown header → send 404 and return null.</li>
     * </ul>
     */
    private String ensureOrValidateSession(HttpExchange exchange, boolean allowCreate) throws IOException {
        String sessionId = exchange.getRequestHeaders().getFirst(MCP_SESSION_ID);
        if (sessionId != null && !sessionId.isEmpty()) {
            if (!activeSessions.containsKey(sessionId)) {
                exchange.sendResponseHeaders(404, -1);
                return null;
            }
            return sessionId;
        }
        if (!allowCreate) {
            exchange.sendResponseHeaders(404, -1);
            return null;
        }
        sessionId = UUID.randomUUID().toString();
        activeSessions.put(sessionId, new Session());
        return sessionId;
    }

    private boolean isInitializeRequest(String body) {
        return "initialize".equals(extractJsonStringValue(body, "method"));
    }

    private void handleGet(HttpExchange exchange) throws IOException {
        if (isModernRequest(exchange, false)) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }

        String sessionId = ensureOrValidateSession(exchange, true);
        if (sessionId == null) {
            return;
        }

        exchange.getResponseHeaders().set("Content-Type", "text/event-stream; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");
        exchange.getResponseHeaders().set("Connection", "keep-alive");
        exchange.getResponseHeaders().set(MCP_SESSION_ID, sessionId);
        exchange.sendResponseHeaders(200, 0);

        PrintWriter writer = new PrintWriter(exchange.getResponseBody(), true);
        Session session = activeSessions.get(sessionId);
        if (session != null) {
            session.writer = writer;
        }
        try {
            while (running.get()) {
                synchronized (writer) {
                    writer.write(": keep-alive\n\n");
                    writer.flush();
                    if (writer.checkError()) {
                        break;
                    }
                }
                Thread.sleep(500);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            Session removed = activeSessions.remove(sessionId);
            if (removed != null && removed.writer != null) {
                removed.writer = null;
            }
            if (removed != null && messageHandler != null) {
                try {
                    messageHandler.onSessionClosed(sessionId);
                } catch (Exception e) {
                    log.warn("Error notifying session close for {}", sessionId, e);
                }
            }
            exchange.close();
        }
    }

    private void handleDelete(HttpExchange exchange) throws IOException {
        if (isModernRequest(exchange, false)) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }

        String sessionId = exchange.getRequestHeaders().getFirst(MCP_SESSION_ID);
        if (sessionId == null || sessionId.isEmpty()) {
            exchange.sendResponseHeaders(400, -1);
            return;
        }

        Session removed = activeSessions.remove(sessionId);
        if (removed == null) {
            exchange.sendResponseHeaders(404, -1);
            return;
        }

        if (removed.writer != null) {
            removed.writer.close();
        }
        if (messageHandler != null) {
            messageHandler.onSessionClosed(sessionId);
        }
        exchange.sendResponseHeaders(200, -1);
    }

    private boolean isModernPost(HttpExchange exchange, String body) {
        String header = exchange.getRequestHeaders().getFirst(MCP_PROTOCOL_VERSION);
        if (header != null && !header.isEmpty()) {
            ProtocolVersion version = ProtocolVersion.parse(header);
            if (version == null) {
                // Unknown version: treat as modern to avoid creating a legacy session.
                return true;
            }
            return version.getEra() == ProtocolEra.MODERN;
        }

        // No header: inspect the body for a legacy initialize request.
        if (body != null && !body.isEmpty()) {
            String method = extractJsonStringValue(body, "method");
            if ("initialize".equals(method)) {
                String requestedVersion = extractJsonStringValue(body, "protocolVersion");
                ProtocolVersion version = ProtocolVersion.parse(requestedVersion);
                if (version != null && version.getEra() == ProtocolEra.LEGACY) {
                    return false;
                }
            }
        }

        return true;
    }

    private String extractJsonStringValue(String json, String key) {
        Pattern pattern = Pattern.compile("\\\"" + Pattern.quote(key) + "\\\"\\s*:\\s*\\\"([^\\\"]*)\\\"");
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? matcher.group(1) : null;
    }

    private void setModernProtocolVersionHeader(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst(MCP_PROTOCOL_VERSION);
        ProtocolVersion version = ProtocolVersion.parse(header);
        if (version != null && version.isSupported()) {
            exchange.getResponseHeaders().set(MCP_PROTOCOL_VERSION, version.getValue());
        } else {
            exchange.getResponseHeaders().set(MCP_PROTOCOL_VERSION,
                    ProtocolVersion.DEFAULT_MODERN.getValue());
        }
    }

    private boolean isModernRequest(HttpExchange exchange, boolean defaultWhenNoHeader) {
        String header = exchange.getRequestHeaders().getFirst(MCP_PROTOCOL_VERSION);
        if (header == null || header.isEmpty()) {
            return defaultWhenNoHeader;
        }
        ProtocolVersion version = ProtocolVersion.parse(header);
        if (version == null) {
            // Unknown version: treat as modern to avoid creating a legacy session.
            return true;
        }
        return version.getEra() == ProtocolEra.MODERN;
    }

    private Map<String, String> extractHeaders(HttpExchange exchange) {
        Map<String, String> headers = new HashMap<String, String>();
        for (Map.Entry<String, List<String>> entry : exchange.getRequestHeaders().entrySet()) {
            List<String> values = entry.getValue();
            if (values != null && !values.isEmpty()) {
                headers.put(entry.getKey(), values.get(0));
            }
        }
        return headers;
    }

    private String readBody(HttpExchange exchange) throws IOException {
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8));
        StringBuilder body = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            body.append(line);
        }
        return body.toString();
    }

    private void writeSseEvent(PrintWriter writer, String eventType, String data) {
        synchronized (writer) {
            writer.write("event: " + eventType + "\n");
            writer.write("data: " + data + "\n\n");
            writer.flush();
        }
    }

    private static final class Session {
        private volatile PrintWriter writer;
    }
}
