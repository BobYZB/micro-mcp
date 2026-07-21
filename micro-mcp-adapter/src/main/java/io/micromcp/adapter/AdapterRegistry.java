package io.micromcp.adapter;

import java.util.List;

/**
 * Looks up {@link ProtocolAdapter} implementations via {@link ProtocolAdapterFactory} SPI.
 */
public final class AdapterRegistry {

    private AdapterRegistry() {
    }

    /**
     * Creates an adapter matching the requested protocol.
     *
     * @throws IllegalArgumentException if no factory supports the requested protocol
     */
    public static ProtocolAdapter create(String protocol, AdapterConfig config) {
        throw new UnsupportedOperationException("not implemented");
    }

    /**
     * Returns the protocol names available on the classpath.
     */
    public static List<String> availableProtocols() {
        throw new UnsupportedOperationException("not implemented");
    }
}
