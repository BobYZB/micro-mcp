package io.micromcp.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Default thread-safe implementation of McpRegistry using ConcurrentHashMap.
 */
public final class DefaultMcpRegistry implements McpRegistry {

    private final ConcurrentHashMap<String, ToolDefinition> tools =
            new ConcurrentHashMap<String, ToolDefinition>();

    private final ConcurrentHashMap<String, ResourceDefinition> resources =
            new ConcurrentHashMap<String, ResourceDefinition>();

    private final ConcurrentHashMap<String, ResourceTemplateDefinition> resourceTemplates =
            new ConcurrentHashMap<String, ResourceTemplateDefinition>();

    private final ConcurrentHashMap<String, PromptDefinition> prompts =
            new ConcurrentHashMap<String, PromptDefinition>();

    // --- Tools ---

    @Override
    public void registerTool(ToolDefinition tool) {
        if (tool == null) {
            throw new IllegalArgumentException("tool cannot be null");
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
        return Collections.unmodifiableList(new ArrayList<ToolDefinition>(tools.values()));
    }

    // --- Resources ---

    @Override
    public void registerResource(ResourceDefinition resource) {
        if (resource == null) {
            throw new IllegalArgumentException("resource cannot be null");
        }
        resources.put(resource.getUri(), resource);
    }

    @Override
    public ResourceDefinition getResource(String uri) {
        return resources.get(uri);
    }

    @Override
    public List<ResourceDefinition> listResources() {
        return Collections.unmodifiableList(new ArrayList<ResourceDefinition>(resources.values()));
    }

    @Override
    public void registerResourceTemplate(ResourceTemplateDefinition resourceTemplate) {
        if (resourceTemplate == null) {
            throw new IllegalArgumentException("resourceTemplate cannot be null");
        }
        resourceTemplates.put(resourceTemplate.getUriTemplate(), resourceTemplate);
    }

    @Override
    public ResourceTemplateDefinition getResourceTemplate(String uriTemplate) {
        return resourceTemplates.get(uriTemplate);
    }

    @Override
    public List<ResourceTemplateDefinition> listResourceTemplates() {
        return Collections.unmodifiableList(
                new ArrayList<ResourceTemplateDefinition>(resourceTemplates.values()));
    }

    // --- Prompts ---

    @Override
    public void registerPrompt(PromptDefinition prompt) {
        if (prompt == null) {
            throw new IllegalArgumentException("prompt cannot be null");
        }
        prompts.put(prompt.getName(), prompt);
    }

    @Override
    public PromptDefinition getPrompt(String name) {
        return prompts.get(name);
    }

    @Override
    public List<PromptDefinition> listPrompts() {
        return Collections.unmodifiableList(new ArrayList<PromptDefinition>(prompts.values()));
    }
}
