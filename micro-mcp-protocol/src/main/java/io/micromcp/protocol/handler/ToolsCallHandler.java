package io.micromcp.protocol.handler;

import io.micromcp.core.*;
import io.micromcp.protocol.JsonRpcError;
import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.MethodHandler;

import java.util.*;

public class ToolsCallHandler implements MethodHandler {

    private final McpRegistry registry;

    public ToolsCallHandler(McpRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Object handle(Map<String, Object> params) throws JsonRpcException {
        String name = (String) params.get("name");
        Map<String, Object> arguments = (Map<String, Object>) params.get("arguments");
        if (arguments == null) arguments = new HashMap<String, Object>();

        ToolDefinition tool = registry.getTool(name);
        if (tool == null) {
            throw new JsonRpcException(JsonRpcError.INVALID_PARAMS, "Tool not found: " + name);
        }

        try {
            ToolResult result = tool.getInvoker().invoke(arguments);
            Map<String, Object> response = new HashMap<String, Object>();
            response.put("content", result.getContent());
            response.put("isError", result.isError());
            return response;
        } catch (ToolInvocationException e) {
            ContentItem error = new ContentItem();
            error.setType("text");
            error.setText(e.getMessage());
            Map<String, Object> response = new HashMap<String, Object>();
            response.put("content", Collections.singletonList(error));
            response.put("isError", true);
            return response;
        }
    }
}
