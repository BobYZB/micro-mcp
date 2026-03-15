package io.micromcp.server;

import io.micromcp.core.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class DefaultMcpRegistry implements McpRegistry {
    private final ConcurrentHashMap<String, ToolDefinition> tools = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ResourceDefinition> resources = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, PromptDefinition> prompts = new ConcurrentHashMap<>();

    @Override
    public void registerTool(ToolDefinition tool) {
        if (tools.containsKey(tool.getName())) {
            System.err.println("WARN: Tool " + tool.getName() + " already registered, overwriting");
        }
        tools.put(tool.getName(), tool);
    }

    @Override
    public void unregisterTool(String name) {
        tools.remove(name);
    }

    @Override
    public ToolDefinition getTool(String name) {
        return tools.get(name);
    }

    @Override
    public List<ToolDefinition> listTools() {
        return new ArrayList<>(tools.values());
    }

    @Override
    public void registerResource(ResourceDefinition resource) {
        resources.put(resource.getUri(), resource);
    }

    @Override
    public ResourceDefinition getResource(String uri) {
        return resources.get(uri);
    }

    @Override
    public List<ResourceDefinition> listResources() {
        return new ArrayList<>(resources.values());
    }

    @Override
    public void registerPrompt(PromptDefinition prompt) {
        prompts.put(prompt.getName(), prompt);
    }

    @Override
    public PromptDefinition getPrompt(String name) {
        return prompts.get(name);
    }

    @Override
    public List<PromptDefinition> listPrompts() {
        return new ArrayList<>(prompts.values());
    }
}
