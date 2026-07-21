package io.micromcp.transport;

import java.util.List;

/**
 * Looks up {@link McpTransport} implementations via {@link McpTransportFactory} SPI.
 */
public final class TransportRegistry {

    private TransportRegistry() {
    }

    /**
     * Creates a transport matching the type in {@code config}.
     *
     * @throws IllegalArgumentException if no factory supports the requested type
     */
    public static McpTransport create(TransportConfig config) {
        throw new UnsupportedOperationException("not implemented");
    }

    /**
     * Returns the transport type identifiers available on the classpath.
     */
    public static List<String> availableTypes() {
        throw new UnsupportedOperationException("not implemented");
    }
}
