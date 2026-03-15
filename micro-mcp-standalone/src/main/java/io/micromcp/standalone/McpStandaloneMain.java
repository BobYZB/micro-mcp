package io.micromcp.standalone;

import io.micromcp.config.*;
import io.micromcp.server.*;

public class McpStandaloneMain {
    public static void main(String[] args) {
        String configPath = null;
        boolean forceStdio = false;

        for (int i = 0; i < args.length; i++) {
            if ("--config".equals(args[i]) && i + 1 < args.length) {
                configPath = args[++i];
            } else if ("--transport".equals(args[i]) && i + 1 < args.length && "stdio".equals(args[i + 1])) {
                forceStdio = true;
                i++;
            }
        }

        try {
            McpConfigLoader loader = new McpConfigLoader();
            McpServerConfig config;
            if (configPath != null) {
                config = loader.load(configPath);
            } else {
                config = loader.loadFromClasspath();
            }

            McpServerBuilder builder = new McpServerBuilder();
            if (config.getServer() != null) {
                builder.serverName(config.getServer().getName())
                       .serverVersion(config.getServer().getVersion());
            }

            if (forceStdio) {
                builder.transport(new io.micromcp.transport.stdio.StdioTransport());
            } else if (config.getTransport() != null) {
                builder.sseTransport(config.getTransport().getPort());
            }

            for (AdapterConfig adapter : config.getAdapters()) {
                builder.addAdapter(adapter);
            }

            final McpServer server = builder.build();

            Runtime.getRuntime().addShutdownHook(new Thread() {
                public void run() {
                    server.stop();
                }
            });

            server.start();
            System.out.println("MCP Server started");

            Thread.currentThread().join();
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }
}
