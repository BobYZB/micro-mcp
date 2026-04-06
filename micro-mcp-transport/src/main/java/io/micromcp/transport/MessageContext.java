package io.micromcp.transport;

import java.util.Map;

/**
 * Envelope for a message received by the transport layer.
 */
public class MessageContext {

    private final String sessionId;
    private final String rawMessage;
    private final Map<String, String> headers;
    private final long timestamp;

    public MessageContext(String sessionId, String rawMessage,
                          Map<String, String> headers, long timestamp) {
        this.sessionId = sessionId;
        this.rawMessage = rawMessage;
        this.headers = headers;
        this.timestamp = timestamp;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getRawMessage() {
        return rawMessage;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
