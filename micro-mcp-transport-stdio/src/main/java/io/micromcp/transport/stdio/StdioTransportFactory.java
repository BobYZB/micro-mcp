package io.micromcp.transport.stdio;

import io.micromcp.config.TransportConfig;
import io.micromcp.transport.*;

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
