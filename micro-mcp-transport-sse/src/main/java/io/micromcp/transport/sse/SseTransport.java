package io.micromcp.transport.sse;

import com.sun.net.httpserver.*;
import io.micromcp.core.McpException;
import io.micromcp.transport.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SseTransport implements McpTransport {
    private final int port;
    private final String basePath;
    private HttpServer server;
    private MessageHandler handler;
    private final ConcurrentHashMap<String, PrintWriter> sessions = new ConcurrentHashMap<String, PrintWriter>();
    private volatile boolean running = false;

    public SseTransport(int port, String basePath) {
        this.port = port;
        this.basePath = basePath;
    }

    @Override
    public void start() throws McpException {
        try {
            server = HttpServer.create(new InetSocketAddress(port), 0);
            server.createContext(basePath + "/sse", this::handleSse);
            server.createContext(basePath + "/messages", this::handleMessages);
            server.setExecutor(null);
            server.start();
            running = true;
        } catch (IOException e) {
            throw new McpException("Failed to start SSE transport", e);
        }
    }

    @Override
    public void stop() {
        if (server != null) {
            server.stop(0);
            running = false;
        }
        sessions.clear();
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public void setMessageHandler(MessageHandler handler) {
        this.handler = handler;
    }

    @Override
    public void sendMessage(String sessionId, String message) {
        PrintWriter writer = sessions.get(sessionId);
        if (writer != null) {
            writer.write("data: " + message + "\n\n");
            writer.flush();
        }
    }

    @Override
    public void broadcast(String message) {
        for (PrintWriter writer : sessions.values()) {
            writer.write("data: " + message + "\n\n");
            writer.flush();
        }
    }

    @Override
    public String getType() {
        return "sse";
    }

    private void handleSse(HttpExchange exchange) throws IOException {
        String sessionId = UUID.randomUUID().toString();
        exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");
        exchange.sendResponseHeaders(200, 0);

        PrintWriter writer = new PrintWriter(exchange.getResponseBody());
        sessions.put(sessionId, writer);
        writer.write("event: endpoint\ndata: {\"sessionId\":\"" + sessionId + "\"}\n\n");
        writer.flush();
    }

    private void handleMessages(HttpExchange exchange) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }

        String sessionId = exchange.getRequestURI().getQuery();
        if (sessionId != null && sessionId.startsWith("sessionId=")) {
            sessionId = sessionId.substring(10);
        }

        BufferedReader reader = new BufferedReader(new InputStreamReader(exchange.getRequestBody()));
        String message = reader.readLine();

        if (handler != null && sessionId != null) {
            MessageContext context = new MessageContext();
            context.setSessionId(sessionId);
            context.setRawMessage(message);
            String response = handler.onMessage(context);
            sendMessage(sessionId, response);
        }

        exchange.sendResponseHeaders(202, -1);
    }
}
