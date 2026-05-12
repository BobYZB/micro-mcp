package io.micromcp.transport;

import io.micromcp.core.Lifecycle;
import io.micromcp.core.McpException;

/**
 * Abstraction for MCP transport implementations (SSE, Stdio, WebSocket).
 */
public interface McpTransport extends Lifecycle {

    /**
     * Set the handler to be invoked when a message is received.
     * Must be called before {@link #start()}.
     */
    void setMessageHandler(MessageHandler handler);

    /**
     * Send a message to a specific client session.
     *
     * @param sessionId the session to send to
     * @param message   the JSON string to send
     */
    void sendMessage(String sessionId, String message);

    /**
     * Broadcast a message to all connected sessions.
     *
     * @param message the JSON string to broadcast
     */
    void broadcast(String message);

    /**
     * Returns the transport type identifier (e.g. "sse", "stdio", "websocket").
     */
    String getType();
}
