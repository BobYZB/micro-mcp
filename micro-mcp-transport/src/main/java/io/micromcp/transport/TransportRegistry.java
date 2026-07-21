package io.micromcp.transport;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.ServiceLoader;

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
        if (config == null) {
            throw new IllegalArgumentException("TransportConfig cannot be null");
        }
        String requestedType = config.getType();
        if (requestedType == null || requestedType.trim().isEmpty()) {
            throw new IllegalArgumentException("TransportConfig type cannot be null or empty");
        }

        ServiceLoader<McpTransportFactory> loader = ServiceLoader.load(McpTransportFactory.class);
        for (McpTransportFactory factory : loader) {
            if (requestedType.equalsIgnoreCase(factory.getType())) {
                return factory.create(config);
            }
        }

        throw new IllegalArgumentException(
                "Unsupported transport type: " + requestedType
                        + ". Available types: " + availableTypes());
    }

    /**
     * Returns the transport type identifiers available on the classpath.
     */
    public static List<String> availableTypes() {
        List<String> types = new ArrayList<String>();
        ServiceLoader<McpTransportFactory> loader = ServiceLoader.load(McpTransportFactory.class);
        for (McpTransportFactory factory : loader) {
            types.add(factory.getType());
        }
        Collections.sort(types);
        return types;
    }
}
