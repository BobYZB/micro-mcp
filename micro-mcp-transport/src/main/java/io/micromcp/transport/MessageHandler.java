package io.micromcp.transport;

/**
 * Callback invoked when the transport layer receives an inbound message.
 * Returns the response string to be sent back to the client (may be null for notifications).
 */
@FunctionalInterface
public interface MessageHandler {

    /**
     * Handle an inbound JSON-RPC message.
     *
     * @param context message envelope with sessionId, raw JSON, headers, timestamp
     * @return JSON string response to send back, or null if no response needed
     */
    String onMessage(MessageContext context);
}
