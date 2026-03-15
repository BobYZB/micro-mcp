package io.micromcp.server;

import io.micromcp.config.*;
import io.micromcp.core.McpRegistry;
import io.micromcp.transport.*;

import java.util.ArrayList;
import java.util.List;

public class McpServerBuilder {
    private String serverName = "micro-mcp-server";
    private String serverVersion = "1.0.0";
    private McpTransport transport;
    private McpRegistry registry;
    private List<AdapterConfig> adapters = new ArrayList<>();

    public McpServerBuilder serverName(String name) {
        this.serverName = name;
        return this;
    }

    public McpServerBuilder serverVersion(String version) {
        this.serverVersion = version;
        return this;
    }

    public McpServerBuilder transport(McpTransport transport) {
        this.transport = transport;
        return this;
    }

    public McpServerBuilder sseTransport(int port) {
        this.transport = new io.micromcp.transport.sse.SseTransport(port, "/mcp");
        return this;
    }

    public McpServerBuilder registry(McpRegistry registry) {
        this.registry = registry;
        return this;
    }

    public McpServerBuilder addAdapter(AdapterConfig adapter) {
        this.adapters.add(adapter);
        return this;
    }

    public McpServer build() {
        if (registry == null) {
            registry = new DefaultMcpRegistry();
        }
        if (transport == null) {
            transport = new io.micromcp.transport.sse.SseTransport(8080, "/mcp");
        }

        McpServerConfig config = new McpServerConfig();
        ServerConfig serverConfig = new ServerConfig();
        serverConfig.setName(serverName);
        serverConfig.setVersion(serverVersion);
        config.setServer(serverConfig);
        config.setAdapters(adapters);

        return new McpServer(config, registry, transport);
    }
}
