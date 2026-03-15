package io.micromcp.server;

import io.micromcp.adapter.*;
import io.micromcp.config.*;
import io.micromcp.core.*;
import io.micromcp.protocol.*;
import io.micromcp.protocol.handler.*;
import io.micromcp.transport.*;

import java.util.*;

public class McpServer implements Lifecycle {
    private final McpServerConfig config;
    private final McpRegistry registry;
    private final McpTransport transport;
    private final McpProtocolHandler protocolHandler;
    private final List<ProtocolAdapter> adapters = new ArrayList<>();
    private volatile boolean running = false;

    public McpServer(McpServerConfig config, McpRegistry registry, McpTransport transport) {
        this.config = config;
        this.registry = registry;
        this.transport = transport;
        this.protocolHandler = new McpProtocolHandler();
        setupHandlers();
    }

    private void setupHandlers() {
        ServerConfig serverConfig = config.getServer();
        String name = serverConfig != null ? serverConfig.getName() : "micro-mcp-server";
        String version = serverConfig != null ? serverConfig.getVersion() : "1.0.0";

        protocolHandler.registerHandler("initialize", new InitializeHandler(name, version));
        protocolHandler.registerHandler("tools/list", new ToolsListHandler(registry));
        protocolHandler.registerHandler("tools/call", new ToolsCallHandler(registry));
        protocolHandler.registerHandler("resources/list", new ResourcesListHandler(registry));
        protocolHandler.registerHandler("prompts/list", new PromptsListHandler(registry));
        protocolHandler.registerHandler("ping", new PingHandler());
    }

    @Override
    public void start() throws McpException {
        discoverAndRegisterTools();
        transport.setMessageHandler(new MessageHandler() {
            public String onMessage(MessageContext context) {
                return handleMessage(context.getRawMessage());
            }
        });
        transport.start();
        running = true;
    }

    @Override
    public void stop() {
        for (ProtocolAdapter adapter : adapters) {
            adapter.stop();
        }
        transport.stop();
        running = false;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    private String handleMessage(String message) {
        return message;
    }

    private void discoverAndRegisterTools() {
        ServiceLoader<ProtocolAdapterFactory> loader = ServiceLoader.load(ProtocolAdapterFactory.class);

        for (AdapterConfig adapterConfig : config.getAdapters()) {
            for (ProtocolAdapterFactory factory : loader) {
                if (factory.getProtocol().equals(adapterConfig.getProtocol())) {
                    ProtocolAdapter adapter = factory.create(adapterConfig);
                    adapters.add(adapter);

                    List<ToolDefinition> tools = adapter.discoverTools(adapterConfig);
                    for (ToolDefinition tool : tools) {
                        registry.registerTool(tool);
                    }
                    break;
                }
            }
        }
    }
}
