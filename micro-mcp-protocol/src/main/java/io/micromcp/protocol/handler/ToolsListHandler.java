package io.micromcp.protocol.handler;

import io.micromcp.core.McpRegistry;
import io.micromcp.core.ToolDefinition;
import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.MethodHandler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ToolsListHandler implements MethodHandler {

    private final McpRegistry registry;

    public ToolsListHandler(McpRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Object handle(Map<String, Object> params) throws JsonRpcException {
        List<Map<String, Object>> tools = new ArrayList<Map<String, Object>>();
        for (ToolDefinition tool : registry.listTools()) {
            Map<String, Object> entry = new HashMap<String, Object>();
            entry.put("name", tool.getName());
            entry.put("description", tool.getDescription());
            entry.put("inputSchema", tool.getInputSchema());
            tools.add(entry);
        }
        Map<String, Object> result = new HashMap<String, Object>();
        result.put("tools", tools);
        return result;
    }
}
