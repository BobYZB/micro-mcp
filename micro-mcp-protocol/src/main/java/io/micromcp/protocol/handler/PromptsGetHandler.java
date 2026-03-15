package io.micromcp.protocol.handler;

import io.micromcp.core.*;
import io.micromcp.protocol.JsonRpcError;
import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.MethodHandler;

import java.util.*;

public class PromptsGetHandler implements MethodHandler {

    private final McpRegistry registry;

    public PromptsGetHandler(McpRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Object handle(Map<String, Object> params) throws JsonRpcException {
        String name = (String) params.get("name");
        Map<String, String> arguments = (Map<String, String>) params.get("arguments");
        if (arguments == null) arguments = new HashMap<String, String>();

        PromptDefinition prompt = registry.getPrompt(name);
        if (prompt == null) {
            throw new JsonRpcException(JsonRpcError.INVALID_PARAMS, "Prompt not found: " + name);
        }

        PromptResult result = prompt.getRenderer().render(arguments);
        Map<String, Object> response = new HashMap<String, Object>();
        response.put("description", result.getDescription());
        response.put("messages", result.getMessages());
        return response;
    }
}
