package io.micromcp.transport.sse;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import io.micromcp.core.McpException;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * SSE-based MCP transport using JDK built-in {@code com.sun.net.httpserver}.
 *
 * <p>Exposes two HTTP endpoints:
 * <ul>
 *   <li>{@code GET  <basePath>/sse}      — SSE event stream; client subscribes here</li>
 *   <li>{@code POST <basePath>/messages} — client sends JSON-RPC messages here</li>
 * </ul>
 *
 * <p>On SSE connect, the server assigns a {@code sessionId}, then sends an
 * {@code endpoint} event whose data is the full POST URL including the
 * {@code sessionId} query parameter:
 * <pre>
 * event: endpoint
 * data: http://host:port/mcp/messages?sessionId=&lt;uuid&gt;
 * </pre>
 *
 * <p>When a message arrives on POST, the handler response is pushed back to
 * the same session via the SSE stream as a {@code message} event.
 */
@SuppressWarnings("restriction")
public class SseTransport implements McpTransport {

    private static final Logger log = LoggerFactory.getLogger(SseTransport.class);

    private final TransportConfig config;
    private final AtomicBoolean running = new AtomicBoolean(false);

    /** sessionId → SSE writer for that client */
    private final ConcurrentHashMap<String, PrintWriter> sessions =
            new ConcurrentHashMap<String, PrintWriter>();

    private MessageHandler messageHandler;
    private HttpServer httpServer;

    public SseTransport(TransportConfig config) {
        this.config = config;
    }

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @Override
    public void start() throws McpException {
        if (running.compareAndSet(false, true)) {
            try {
                InetSocketAddress address = new InetSocketAddress(config.getHost(), config.getPort());
                httpServer = HttpServer.create(address, 0);
                httpServer.setExecutor(Executors.newCachedThreadPool());

                String base = config.getBasePath();
                httpServer.createContext(base + "/sse", new SseHandler());
                httpServer.createContext(base + "/messages", new MessagesHandler());

                httpServer.start();
                log.info("SseTransport started on {}:{}{}", config.getHost(), config.getPort(), base);
            } catch (IOException e) {
                running.set(false);
                throw new McpException("Failed to start SSE transport: " + e.getMessage(), e);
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
            notifySessionClosed(new ArrayList<String>(sessions.keySet()));
            sessions.clear();
            log.info("SseTransport stopped");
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
        return "sse";
    }

    @Override
    public void sendMessage(String sessionId, String message) {
        PrintWriter writer = sessions.get(sessionId);
        if (writer == null) {
            log.debug("sendMessage: unknown session {}", sessionId);
            return;
        }
        writeSseEvent(writer, "message", message);
    }

    @Override
    public void broadcast(String message) {
        for (Map.Entry<String, PrintWriter> entry : sessions.entrySet()) {
            writeSseEvent(entry.getValue(), "message", message);
        }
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

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    private void writeSseEvent(PrintWriter writer, String eventType, String data) {
        synchronized (writer) {
            writer.write("event: " + eventType + "\n");
            writer.write("data: " + data + "\n");
            writer.write("\n");
            writer.flush();
        }
    }

    private String buildPostUrl(String sessionId) {
        return "http://" + config.getHost() + ":" + config.getPort()
                + config.getBasePath() + "/messages?sessionId=" + sessionId;
    }

    // -------------------------------------------------------------------------
    // SSE handler — GET <basePath>/sse
    // -------------------------------------------------------------------------

    private final class SseHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpSecurity.handleOptions(exchange, config) || !HttpSecurity.authorize(exchange, config)) {
                return;
            }
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            String sessionId = UUID.randomUUID().toString();

            exchange.getResponseHeaders().set("Content-Type", "text/event-stream; charset=UTF-8");
            exchange.getResponseHeaders().set("Cache-Control", "no-cache");
            exchange.getResponseHeaders().set("Connection", "keep-alive");
            exchange.sendResponseHeaders(200, 0); // 0 = chunked / streaming

            PrintWriter writer = new PrintWriter(exchange.getResponseBody(), true);
            sessions.put(sessionId, writer);
            log.debug("SSE session opened: {}", sessionId);

            try {
                // Send endpoint event so the client knows where to POST
                writeSseEvent(writer, "endpoint", buildPostUrl(sessionId));

                // Keep the connection alive until the client disconnects or the
                // transport is stopped.
                while (running.get()) {
                    Thread.sleep(500);
                    // Check if writer is still usable by writing a comment (keep-alive)
                    synchronized (writer) {
                        writer.write(": keep-alive\n\n");
                        writer.flush();
                        if (writer.checkError()) {
                            break; // client disconnected
                        }
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                log.debug("SSE session {} ended: {}", sessionId, e.getMessage());
            } finally {
                sessions.remove(sessionId);
                log.debug("SSE session closed: {}", sessionId);
                MessageHandler handler = messageHandler;
                if (handler != null) {
                    try {
                        handler.onSessionClosed(sessionId);
                    } catch (Exception e) {
                        log.warn("Error notifying session close for {}", sessionId, e);
                    }
                }
                try {
                    exchange.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Messages handler — POST <basePath>/messages
    // -------------------------------------------------------------------------

    private final class MessagesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpSecurity.handleOptions(exchange, config) || !HttpSecurity.authorize(exchange, config)) {
                return;
            }
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            // Extract sessionId from query string
            String query = exchange.getRequestURI().getQuery();
            String sessionId = extractQueryParam(query, "sessionId");

            // Read request body
            String rawMessage;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(exchange.getRequestBody(), "UTF-8"))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                rawMessage = sb.toString();
            }

            // Reject messages for unknown or missing sessions synchronously.
            if (sessionId == null || !sessions.containsKey(sessionId)) {
                exchange.sendResponseHeaders(404, -1);
                exchange.close();
                return;
            }

            // Acknowledge receipt immediately
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(202, -1);
            exchange.close();

            // Dispatch to handler asynchronously (response goes back via SSE)
            if (messageHandler != null) {
                Map<String, String> headers = new HashMap<String, String>();
                exchange.getRequestHeaders().forEach((key, values) -> {
                    if (!values.isEmpty()) {
                        headers.put(key, values.get(0));
                    }
                });
                MessageContext context = new MessageContext(
                        sessionId, rawMessage, headers, System.currentTimeMillis());

                try {
                    String response = messageHandler.onMessage(context);
                    if (response != null) {
                        sendMessage(sessionId, response);
                    }
                } catch (Exception e) {
                    log.error("Error processing message for session {}", sessionId, e);
                }
            }
        }

        private String extractQueryParam(String query, String key) {
            if (query == null || query.isEmpty()) return null;
            for (String param : query.split("&")) {
                String[] kv = param.split("=", 2);
                if (kv.length == 2 && key.equals(kv[0])) {
                    return kv[1];
                }
            }
            return null;
        }
    }
}
