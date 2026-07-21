package io.micromcp.core;

import java.util.List;

/**
 * Central registry for MCP tools, resources, and prompts.
 */
public interface McpRegistry {

    // --- Tools ---

    void registerTool(ToolDefinition tool);

    void unregisterTool(String name);

    ToolDefinition getTool(String name);

    List<ToolDefinition> listTools();

    // --- Resources ---

    void registerResource(ResourceDefinition resource);

    ResourceDefinition getResource(String uri);

    List<ResourceDefinition> listResources();

    void registerResourceTemplate(ResourceTemplateDefinition resourceTemplate);

    ResourceTemplateDefinition getResourceTemplate(String uriTemplate);

    List<ResourceTemplateDefinition> listResourceTemplates();

    // --- Prompts ---

    void registerPrompt(PromptDefinition prompt);

    PromptDefinition getPrompt(String name);

    List<PromptDefinition> listPrompts();

    void addListChangedListener(ListChangedListener listener);

    void removeListChangedListener(ListChangedListener listener);
}
