package io.micromcp.adapter.rest;

import io.micromcp.adapter.RestEndpointDescriptor;
import io.micromcp.core.ToolResult;

import java.util.HashMap;
import java.util.Map;

public class RestToolInvoker {
    private final SimpleHttpClient httpClient;

    public RestToolInvoker(SimpleHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public ToolResult invoke(RestEndpointDescriptor endpoint, Map<String, Object> arguments) {
        try {
            String path = buildPath(endpoint.getPath(), arguments);
            String body = buildRequestBody(endpoint, arguments);
            String response = httpClient.execute(endpoint.getMethod(), path, null, body);

            ToolResult result = new ToolResult();
            io.micromcp.core.ContentItem item = new io.micromcp.core.ContentItem();
            item.setType("text");
            item.setText(response);
            java.util.List<io.micromcp.core.ContentItem> content = new java.util.ArrayList<>();
            content.add(item);
            result.setContent(content);
            result.setError(false);
            return result;
        } catch (Exception e) {
            ToolResult result = new ToolResult();
            io.micromcp.core.ContentItem item = new io.micromcp.core.ContentItem();
            item.setType("text");
            item.setText(e.getMessage());
            java.util.List<io.micromcp.core.ContentItem> content = new java.util.ArrayList<>();
            content.add(item);
            result.setContent(content);
            result.setError(true);
            return result;
        }
    }

    private String buildPath(String pathTemplate, Map<String, Object> arguments) {
        String path = pathTemplate;
        for (Map.Entry<String, Object> entry : arguments.entrySet()) {
            path = path.replace("{" + entry.getKey() + "}", String.valueOf(entry.getValue()));
        }
        return path;
    }

    private String buildRequestBody(RestEndpointDescriptor endpoint, Map<String, Object> arguments) {
        if (endpoint.getRequestBody() == null) {
            return null;
        }

        Map<String, Object> bodyMap = new HashMap<>();
        for (String key : endpoint.getRequestBody().getProperties().keySet()) {
            if (arguments.containsKey(key)) {
                bodyMap.put(key, arguments.get(key));
            }
        }
        return toJson(bodyMap);
    }

    private String toJson(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!first) sb.append(",");
            sb.append("\"").append(entry.getKey()).append("\":");
            Object value = entry.getValue();
            if (value instanceof String) {
                sb.append("\"").append(value).append("\"");
            } else {
                sb.append(value);
            }
            first = false;
        }
        sb.append("}");
        return sb.toString();
    }
}
