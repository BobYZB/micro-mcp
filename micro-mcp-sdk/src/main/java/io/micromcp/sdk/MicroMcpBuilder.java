package io.micromcp.sdk;

import io.micromcp.config.*;
import io.micromcp.server.*;
import io.micromcp.transport.sse.SseTransport;
import io.micromcp.transport.stdio.StdioTransport;

public class MicroMcpBuilder {
    private String[] scanPackages;
    private int port = 8080;
    private String transport = "sse";
    private String configFile;

    public MicroMcpBuilder scanPackages(String... packages) { this.scanPackages = packages; return this; }
    public MicroMcpBuilder port(int port) { this.port = port; return this; }
    public MicroMcpBuilder transport(String type) { this.transport = type; return this; }
    public MicroMcpBuilder configFile(String path) { this.configFile = path; return this; }

    public MicroMcp build() {
        McpServerConfig config;
        McpConfigLoader loader = new McpConfigLoader();
        if (configFile != null) {
            try { config = loader.load(configFile); }
            catch (Exception e) { config = loader.loadFromClasspath(); }
        } else {
            config = loader.loadFromClasspath();
        }

        McpServerBuilder builder = new McpServerBuilder()
                .serverName(config.getServer() != null ? config.getServer().getName() : "micro-mcp")
                .serverVersion(config.getServer() != null ? config.getServer().getVersion() : "1.0.0");

        if ("stdio".equalsIgnoreCase(transport)) {
            builder.transport(new StdioTransport());
        } else {
            builder.transport(new SseTransport(port, "/mcp"));
        }

        McpServer server = builder.build();
        return new MicroMcp(server);
    }
}
