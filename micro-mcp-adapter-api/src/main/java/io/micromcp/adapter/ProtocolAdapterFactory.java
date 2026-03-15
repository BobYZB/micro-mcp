package io.micromcp.adapter;

import io.micromcp.config.AdapterConfig;

public interface ProtocolAdapterFactory {
    String getProtocol();
    ProtocolAdapter create(AdapterConfig config);
}
