package io.micromcp.server;

import io.micromcp.core.DefaultMcpRegistry;
import io.micromcp.core.McpRegistry;
import io.micromcp.protocol.JsonRpcCodec;
import io.micromcp.protocol.McpProtocolHandler;
import io.micromcp.transport.McpTransport;

/**
 * Fluent builder for {@link McpServer}.
 */
public class McpServerBuilder {

    private McpTransport transport;
    private McpRegistry registry;
    private String serverName = "micro-mcp";
    private String serverVersion = "1.0.0";

    McpServerBuilder() {
    }

    public McpServerBuilder transport(McpTransport transport) {
        this.transport = transport;
        return this;
    }

    public McpServerBuilder registry(McpRegistry registry) {
        this.registry = registry;
        return this;
    }

    public McpServerBuilder serverName(String serverName) {
        this.serverName = serverName;
        return this;
    }

    public McpServerBuilder serverVersion(String serverVersion) {
        this.serverVersion = serverVersion;
        return this;
    }

    /**
     * Build and return the configured {@link McpServer}.
     *
     * @throws IllegalStateException if no transport has been set
     */
    public McpServer build() {
        if (transport == null) {
            throw new IllegalStateException("McpServer requires a transport — call transport(...) before build()");
        }

        McpRegistry effectiveRegistry = registry != null ? registry : new DefaultMcpRegistry();
        McpProtocolHandler protocolHandler = new McpProtocolHandler(effectiveRegistry);
        JsonRpcCodec codec = new JsonRpcCodec();

        return new McpServer(transport, effectiveRegistry, protocolHandler, codec);
    }
}
