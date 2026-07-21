package io.micromcp.adapter.rest;

import io.micromcp.adapter.AdapterConfig;
import io.micromcp.adapter.ProtocolAdapter;
import io.micromcp.core.McpException;
import io.micromcp.core.PromptDefinition;
import io.micromcp.core.ResourceDefinition;
import io.micromcp.core.ToolDefinition;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * REST protocol adapter — discovers MCP tools from annotated classes
 * and wires them with {@link RestToolInvoker} instances.
 */
public class RestProtocolAdapter implements ProtocolAdapter {

    private final AdapterConfig config;
    private final AnnotationDiscoveryStrategy discoveryStrategy;
    private final OpenApiDiscoveryStrategy openApiDiscoveryStrategy;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public RestProtocolAdapter(AdapterConfig config) {
        this.config = config;
        this.discoveryStrategy = new AnnotationDiscoveryStrategy();
        this.openApiDiscoveryStrategy = new OpenApiDiscoveryStrategy();
    }

    @Override
    public String getProtocol() {
        return "rest";
    }

    @Override
    public List<ToolDefinition> discoverTools(List<Class<?>> classes) {
        return discoveryStrategy.discover(classes, config);
    }

    @Override
    public List<ResourceDefinition> discoverResources(List<Class<?>> classes) {
        return discoveryStrategy.discoverResources(classes);
    }

    @Override
    public List<PromptDefinition> discoverPrompts(List<Class<?>> classes) {
        return discoveryStrategy.discoverPrompts(classes);
    }

    public List<ToolDefinition> discoverOpenApiTools(String specJson) {
        return openApiDiscoveryStrategy.discover(specJson, config);
    }

    @Override
    public void start() throws McpException {
        running.set(true);
    }

    @Override
    public void stop() {
        running.set(false);
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }
}
