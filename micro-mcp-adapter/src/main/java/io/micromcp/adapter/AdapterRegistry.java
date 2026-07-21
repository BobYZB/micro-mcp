package io.micromcp.adapter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.ServiceLoader;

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
        if (protocol == null || protocol.trim().isEmpty()) {
            throw new IllegalArgumentException("Protocol cannot be null or empty");
        }
        if (config == null) {
            throw new IllegalArgumentException("AdapterConfig cannot be null");
        }

        ServiceLoader<ProtocolAdapterFactory> loader = ServiceLoader.load(ProtocolAdapterFactory.class);
        for (ProtocolAdapterFactory factory : loader) {
            if (protocol.equalsIgnoreCase(factory.getProtocol())) {
                return factory.create(config);
            }
        }

        throw new IllegalArgumentException(
                "Unsupported protocol: " + protocol
                        + ". Available protocols: " + availableProtocols());
    }

    /**
     * Returns the protocol names available on the classpath.
     */
    public static List<String> availableProtocols() {
        List<String> protocols = new ArrayList<String>();
        ServiceLoader<ProtocolAdapterFactory> loader = ServiceLoader.load(ProtocolAdapterFactory.class);
        for (ProtocolAdapterFactory factory : loader) {
            protocols.add(factory.getProtocol());
        }
        Collections.sort(protocols);
        return protocols;
    }
}
