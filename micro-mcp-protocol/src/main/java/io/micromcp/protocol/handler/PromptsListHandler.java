package io.micromcp.protocol.handler;

import io.micromcp.core.*;
import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.MethodHandler;

import java.util.*;

public class PromptsListHandler implements MethodHandler {

    private final McpRegistry registry;

    public PromptsListHandler(McpRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Object handle(Map<String, Object> params) throws JsonRpcException {
        List<Map<String, Object>> prompts = new ArrayList<Map<String, Object>>();
        for (PromptDefinition prompt : registry.listPrompts()) {
            Map<String, Object> entry = new HashMap<String, Object>();
            entry.put("name", prompt.getName());
            entry.put("description", prompt.getDescription());

            List<Map<String, Object>> args = new ArrayList<Map<String, Object>>();
            for (PromptArgument arg : prompt.getArguments()) {
                Map<String, Object> argEntry = new HashMap<String, Object>();
                argEntry.put("name", arg.getName());
                argEntry.put("description", arg.getDescription());
                argEntry.put("required", arg.isRequired());
                args.add(argEntry);
            }
            entry.put("arguments", args);
            prompts.add(entry);
        }
        Map<String, Object> result = new HashMap<String, Object>();
        result.put("prompts", prompts);
        return result;
    }
}
