package io.micromcp.transport.websocket;

import io.micromcp.core.McpException;
import io.micromcp.transport.*;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

import java.net.InetSocketAddress;
import java.util.concurrent.ConcurrentHashMap;

public class WebSocketTransport implements McpTransport {
    private MessageHandler handler;
    private final ConcurrentHashMap<String, WebSocket> sessions = new ConcurrentHashMap<>();
    private volatile boolean running = false;
    private final WebSocketServer server;

    public WebSocketTransport(int port) {
        this.server = new WebSocketServer(new InetSocketAddress(port)) {
            @Override
            public void onOpen(WebSocket conn, ClientHandshake handshake) {
                String sessionId = conn.getRemoteSocketAddress().toString();
                sessions.put(sessionId, conn);
            }

            @Override
            public void onClose(WebSocket conn, int code, String reason, boolean remote) {
                sessions.values().remove(conn);
            }

            @Override
            public void onMessage(WebSocket conn, String message) {
                if (handler != null) {
                    String sessionId = conn.getRemoteSocketAddress().toString();
                    MessageContext context = new MessageContext();
                    context.setSessionId(sessionId);
                    context.setRawMessage(message);
                    String response = handler.onMessage(context);
                    if (response != null) {
                        conn.send(response);
                    }
                }
            }

            @Override
            public void onError(WebSocket conn, Exception ex) {
            }

            @Override
            public void onStart() {
            }
        };
    }

    @Override
    public void start() throws McpException {
        server.start();
        running = true;
    }

    @Override
    public void stop() {
        try {
            server.stop();
        } catch (Exception e) {
        }
        running = false;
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
        WebSocket conn = sessions.get(sessionId);
        if (conn != null && conn.isOpen()) {
            conn.send(message);
        }
    }

    @Override
    public void broadcast(String message) {
        for (WebSocket conn : sessions.values()) {
            if (conn.isOpen()) {
                conn.send(message);
            }
        }
    }

    @Override
    public String getType() {
        return "websocket";
    }
}
