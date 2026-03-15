package io.micromcp.adapter.rest;

import io.micromcp.adapter.*;
import io.micromcp.config.AdapterConfig;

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
