package io.micromcp.core;

import java.util.List;

public interface McpRegistry {
    void registerTool(ToolDefinition tool);
    void unregisterTool(String name);
    ToolDefinition getTool(String name);
    List<ToolDefinition> listTools();

    void registerResource(ResourceDefinition resource);
    ResourceDefinition getResource(String uri);
    List<ResourceDefinition> listResources();

    void registerPrompt(PromptDefinition prompt);
    PromptDefinition getPrompt(String name);
    List<PromptDefinition> listPrompts();
}
