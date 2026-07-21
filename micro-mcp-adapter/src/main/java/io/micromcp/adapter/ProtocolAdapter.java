package io.micromcp.adapter;

import io.micromcp.core.Lifecycle;
import io.micromcp.core.PromptDefinition;
import io.micromcp.core.ResourceDefinition;
import io.micromcp.core.ToolDefinition;

import java.util.Collections;
import java.util.List;

/**
 * Abstraction for a protocol adapter that discovers MCP tools from a backend service.
 */
public interface ProtocolAdapter extends Lifecycle {

    /**
     * Returns the protocol identifier (e.g. "rest").
     */
    String getProtocol();

    /**
     * Discover tools from the given list of annotated classes using this adapter's config.
     *
     * @param classes annotated classes to scan
     * @return list of discovered ToolDefinition instances
     */
    List<ToolDefinition> discoverTools(List<Class<?>> classes);

    default List<ResourceDefinition> discoverResources(List<Class<?>> classes) {
        return Collections.emptyList();
    }

    default List<PromptDefinition> discoverPrompts(List<Class<?>> classes) {
        return Collections.emptyList();
    }
}
