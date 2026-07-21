package io.micromcp.transport;

/**
 * SPI factory for creating {@link McpTransport} instances.
 */
public interface McpTransportFactory {

    /**
     * Returns the transport type identifier (e.g. "sse", "stdio", "streamable-http").
     */
    String getType();

    /**
     * Creates a new transport instance from the given configuration.
     */
    McpTransport create(TransportConfig config);
}
