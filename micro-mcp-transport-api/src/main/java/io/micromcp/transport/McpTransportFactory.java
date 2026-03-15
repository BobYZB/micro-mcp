package io.micromcp.transport;

import io.micromcp.config.TransportConfig;

public interface McpTransportFactory {
    String getType();
    McpTransport create(TransportConfig config);
}
