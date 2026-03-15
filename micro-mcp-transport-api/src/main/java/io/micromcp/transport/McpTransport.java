package io.micromcp.transport;

import io.micromcp.core.Lifecycle;

public interface McpTransport extends Lifecycle {
    void setMessageHandler(MessageHandler handler);
    void sendMessage(String sessionId, String message);
    void broadcast(String message);
    String getType();
}
