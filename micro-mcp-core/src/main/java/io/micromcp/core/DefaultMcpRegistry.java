package io.micromcp.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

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

    private final CopyOnWriteArrayList<ListChangedListener> listChangedListeners =
            new CopyOnWriteArrayList<ListChangedListener>();

    // --- Tools ---

    @Override
    public void registerTool(ToolDefinition tool) {
        if (tool == null) {
            throw new IllegalArgumentException("tool cannot be null");
        }
        tools.put(tool.getName(), tool);
        notifyListChanged("tools");
    }

    @Override
    public void unregisterTool(String name) {
        if (tools.remove(name) != null) {
            notifyListChanged("tools");
        }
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
        notifyListChanged("resources");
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
        notifyListChanged("resources");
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
        notifyListChanged("prompts");
    }

    @Override
    public PromptDefinition getPrompt(String name) {
        return prompts.get(name);
    }

    @Override
    public List<PromptDefinition> listPrompts() {
        return Collections.unmodifiableList(new ArrayList<PromptDefinition>(prompts.values()));
    }

    @Override
    public void addListChangedListener(ListChangedListener listener) {
        if (listener != null) {
            listChangedListeners.add(listener);
        }
    }

    @Override
    public void removeListChangedListener(ListChangedListener listener) {
        listChangedListeners.remove(listener);
    }

    private void notifyListChanged(String listName) {
        for (ListChangedListener listener : listChangedListeners) {
            listener.onListChanged(listName);
        }
    }
}
