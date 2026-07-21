package io.micromcp.adapter;

/**
 * SPI factory for creating {@link ProtocolAdapter} instances.
 */
public interface ProtocolAdapterFactory {

    /**
     * Returns the protocol name (e.g. "rest").
     */
    String getProtocol();

    /**
     * Creates a new adapter instance from the given configuration.
     */
    ProtocolAdapter create(AdapterConfig config);
}
