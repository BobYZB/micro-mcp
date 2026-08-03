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
    private final String transportType;

    /**
     * Creates a message context without an explicit transport type.
     *
     * <p>The transport type defaults to {@code null}, which callers should
     * interpret as legacy/unknown for protocol-era detection.
     */
    public MessageContext(String sessionId, String rawMessage,
                          Map<String, String> headers, long timestamp) {
        this(sessionId, rawMessage, headers, timestamp, null);
    }

    public MessageContext(String sessionId, String rawMessage,
                          Map<String, String> headers, long timestamp,
                          String transportType) {
        this.sessionId = sessionId;
        this.rawMessage = rawMessage;
        this.headers = headers;
        this.timestamp = timestamp;
        this.transportType = transportType;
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

    /**
     * Returns the type of transport that delivered this message (e.g. {@code sse},
     * {@code streamable-http}, {@code stdio}), or {@code null} if unspecified.
     */
    public String getTransportType() {
        return transportType;
    }
}
