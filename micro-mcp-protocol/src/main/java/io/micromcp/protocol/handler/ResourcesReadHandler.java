package io.micromcp.protocol.handler;

import io.micromcp.core.*;
import io.micromcp.protocol.JsonRpcError;
import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.MethodHandler;

import java.util.*;

public class ResourcesReadHandler implements MethodHandler {

    private final McpRegistry registry;

    public ResourcesReadHandler(McpRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Object handle(Map<String, Object> params) throws JsonRpcException {
        String uri = (String) params.get("uri");
        if (uri == null) {
            throw new JsonRpcException(JsonRpcError.INVALID_PARAMS, "Missing uri parameter");
        }

        ResourceDefinition resource = registry.getResource(uri);
        if (resource == null) {
            throw new JsonRpcException(JsonRpcError.INVALID_PARAMS, "Resource not found: " + uri);
        }

        try {
            ResourceContent content = resource.getReader().read(uri);
            Map<String, Object> result = new HashMap<String, Object>();
            List<Map<String, Object>> contents = new ArrayList<Map<String, Object>>();
            Map<String, Object> entry = new HashMap<String, Object>();
            entry.put("uri", content.getUri());
            entry.put("mimeType", content.getMimeType());
            if (content.getText() != null) entry.put("text", content.getText());
            if (content.getBlob() != null) entry.put("blob", content.getBlob());
            contents.add(entry);
            result.put("contents", contents);
            return result;
        } catch (ResourceReadException e) {
            throw new JsonRpcException(JsonRpcError.INTERNAL_ERROR, e.getMessage());
        }
    }
}
