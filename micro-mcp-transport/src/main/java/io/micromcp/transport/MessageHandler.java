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
    /**
     * Invoked when a transport detects that a session has ended.
     *
     * <p>The default implementation does nothing; session-aware transports should
     * call this hook so the server can discard per-session state.
     *
     * @param sessionId the session that has ended
     */
    default void onSessionClosed(String sessionId) {
        // no-op by default
    }
}
