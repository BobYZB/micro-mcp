package io.micromcp.transport.sse;

import io.micromcp.transport.McpTransport;
import io.micromcp.transport.McpTransportFactory;
import io.micromcp.transport.TransportConfig;

/**
 * SPI factory for the SSE transport.
 */
public class SseTransportFactory implements McpTransportFactory {

    @Override
    public String getType() {
        return "sse";
    }

    @Override
    public McpTransport create(TransportConfig config) {
        return new SseTransport(config);
    }
}
