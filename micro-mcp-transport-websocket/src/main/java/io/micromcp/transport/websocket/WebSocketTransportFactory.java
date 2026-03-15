package io.micromcp.transport.websocket;

import io.micromcp.config.TransportConfig;
import io.micromcp.transport.*;

public class WebSocketTransportFactory implements McpTransportFactory {
    @Override
    public String getType() {
        return "websocket";
    }

    @Override
    public McpTransport create(TransportConfig config) {
        return new WebSocketTransport(config.getPort());
    }
}
