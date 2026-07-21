package io.micromcp.transport.streamablehttp;

import io.micromcp.transport.McpTransport;
import io.micromcp.transport.McpTransportFactory;
import io.micromcp.transport.TransportConfig;

/**
 * SPI factory for the streamable HTTP transport.
 */
public class StreamableHttpTransportFactory implements McpTransportFactory {

    @Override
    public String getType() {
        return "streamable-http";
    }

    @Override
    public McpTransport create(TransportConfig config) {
        return new StreamableHttpTransport(config);
    }
}
