package io.micromcp.transport.sse;

import io.micromcp.config.TransportConfig;
import io.micromcp.transport.*;

public class SseTransportFactory implements McpTransportFactory {
    @Override
    public String getType() {
        return "sse";
    }

    @Override
    public McpTransport create(TransportConfig config) {
        return new SseTransport(config.getPort(), config.getBasePath());
    }
}
