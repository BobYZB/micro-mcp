package io.micromcp.adapter.rest;

import io.micromcp.adapter.AdapterConfig;
import io.micromcp.adapter.ProtocolAdapter;
import io.micromcp.adapter.ProtocolAdapterFactory;

/**
 * SPI factory for the REST protocol adapter.
 */
public class RestProtocolAdapterFactory implements ProtocolAdapterFactory {

    @Override
    public String getProtocol() {
        return "rest";
    }

    @Override
    public ProtocolAdapter create(AdapterConfig config) {
        return new RestProtocolAdapter(config);
    }
}
