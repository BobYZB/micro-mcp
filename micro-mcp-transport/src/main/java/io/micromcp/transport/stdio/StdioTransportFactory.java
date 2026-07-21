package io.micromcp.transport.stdio;

import io.micromcp.transport.McpTransport;
import io.micromcp.transport.McpTransportFactory;
import io.micromcp.transport.TransportConfig;

/**
 * SPI factory for the stdio transport.
 */
public class StdioTransportFactory implements McpTransportFactory {

    @Override
    public String getType() {
        return "stdio";
    }

    @Override
    public McpTransport create(TransportConfig config) {
        return new StdioTransport();
    }
}
