package io.micromcp.protocol.handler;

import io.micromcp.core.McpRegistry;
import io.micromcp.core.ResourceDefinition;
import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.MethodHandler;

import java.util.*;

public class ResourcesListHandler implements MethodHandler {

    private final McpRegistry registry;

    public ResourcesListHandler(McpRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Object handle(Map<String, Object> params) throws JsonRpcException {
        List<Map<String, Object>> resources = new ArrayList<Map<String, Object>>();
        for (ResourceDefinition resource : registry.listResources()) {
            Map<String, Object> entry = new HashMap<String, Object>();
            entry.put("uri", resource.getUri());
            entry.put("name", resource.getName());
            entry.put("mimeType", resource.getMimeType());
            resources.add(entry);
        }
        Map<String, Object> result = new HashMap<String, Object>();
        result.put("resources", resources);
        return result;
    }
}
