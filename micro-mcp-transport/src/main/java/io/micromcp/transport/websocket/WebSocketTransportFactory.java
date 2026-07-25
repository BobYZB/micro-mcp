package io.micromcp.transport.websocket;

import io.micromcp.transport.McpTransport;
import io.micromcp.transport.McpTransportFactory;
import io.micromcp.transport.TransportConfig;

/**
 * SPI factory for creating {@link WebSocketTransport} instances.
 */
public class WebSocketTransportFactory implements McpTransportFactory {

    @Override
    public String getType() {
        return "websocket";
    }

    @Override
    public McpTransport create(TransportConfig config) {
        return new WebSocketTransport(config);
    }
}
