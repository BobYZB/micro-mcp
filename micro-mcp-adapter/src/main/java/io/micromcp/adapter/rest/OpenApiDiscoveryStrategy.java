package io.micromcp.adapter.rest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.micromcp.adapter.AdapterConfig;
import io.micromcp.core.ToolDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Discovers REST-backed MCP tools from JSON OpenAPI 3.x or Swagger 2.0 specs.
 */
public class OpenApiDiscoveryStrategy {

    public List<ToolDefinition> discover(String specJson, AdapterConfig config) {
        if (specJson == null || specJson.trim().isEmpty()) {
            throw new IllegalArgumentException("specJson cannot be null or empty");
        }

        JsonObject root = JsonParser.parseString(specJson).getAsJsonObject();
        JsonObject paths = object(root, "paths");
        if (paths == null) {
            return new ArrayList<ToolDefinition>();
        }

        List<ToolDefinition> tools = new ArrayList<ToolDefinition>();
        for (Map.Entry<String, JsonElement> pathEntry : paths.entrySet()) {
            if (!pathEntry.getValue().isJsonObject()) {
                continue;
            }
            JsonObject pathItem = pathEntry.getValue().getAsJsonObject();
            List<RestParameter> sharedParameters = parseParameters(arrayLike(pathItem.get("parameters")));
            for (Map.Entry<String, JsonElement> operationEntry : pathItem.entrySet()) {
                String httpMethod = operationEntry.getKey().toUpperCase(Locale.ROOT);
                if (!isHttpMethod(httpMethod) || !operationEntry.getValue().isJsonObject()) {
                    continue;
                }
                JsonObject operation = operationEntry.getValue().getAsJsonObject();
                tools.add(buildTool(pathEntry.getKey(), httpMethod, operation, sharedParameters, config));
            }
        }
        return tools;
    }

    private ToolDefinition buildTool(String path, String httpMethod, JsonObject operation,
                                     List<RestParameter> sharedParameters, AdapterConfig config) {
        List<RestParameter> parameters = new ArrayList<RestParameter>(sharedParameters);
        parameters.addAll(parseParameters(arrayLike(operation.get("parameters"))));

        RestRequestBody requestBody = parseOpenApiRequestBody(operation);
        RestRequestBody swaggerBody = parseSwaggerBody(operation);
        if (requestBody == null) {
            requestBody = swaggerBody;
        }

        String operationId = string(operation, "operationId");
        String toolName = operationId != null ? sanitizeToolName(operationId) : generateToolName(httpMethod, path);
        String description = string(operation, "summary");
        if (description == null) {
            description = string(operation, "description");
        }
        if (description == null) {
            description = httpMethod + " " + path;
        }

        RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                .httpMethod(httpMethod)
                .path(path)
                .description(description)
                .parameters(parameters)
                .requestBody(requestBody)
                .build();

        return ToolDefinition.builder()
                .name(toolName)
                .description(description)
                .invoker(new RestToolInvoker(descriptor, config))
                .build();
    }

    private List<JsonObject> arrayLike(JsonElement element) {
        List<JsonObject> values = new ArrayList<JsonObject>();
        if (element == null || element.isJsonNull()) {
            return values;
        }
        if (element.isJsonArray()) {
            for (JsonElement item : element.getAsJsonArray()) {
                if (item.isJsonObject()) {
                    values.add(item.getAsJsonObject());
                }
            }
        } else if (element.isJsonObject()) {
            values.add(element.getAsJsonObject());
        }
        return values;
    }

    private List<RestParameter> parseParameters(List<JsonObject> parameterObjects) {
        List<RestParameter> parameters = new ArrayList<RestParameter>();
        for (JsonObject parameterObject : parameterObjects) {
            String in = string(parameterObject, "in");
            if ("body".equals(in)) {
                continue;
            }
            String name = string(parameterObject, "name");
            if (name == null) {
                continue;
            }
            JsonObject schema = object(parameterObject, "schema");
            parameters.add(RestParameter.builder()
                    .name(name)
                    .type(schemaType(schema))
                    .location(parameterLocation(in))
                    .required(booleanValue(parameterObject, "required", false))
                    .description(string(parameterObject, "description"))
                    .defaultValue(defaultValue(parameterObject, schema))
                    .build());
        }
        return parameters;
    }

    private RestRequestBody parseOpenApiRequestBody(JsonObject operation) {
        JsonObject requestBody = object(operation, "requestBody");
        if (requestBody == null) {
            return null;
        }

        RestRequestBody body = new RestRequestBody();
        body.setRequired(booleanValue(requestBody, "required", false));
        body.setFlatten(true);

        JsonObject content = object(requestBody, "content");
        if (content != null && !content.entrySet().isEmpty()) {
            String contentType = content.has("application/json")
                    ? "application/json"
                    : content.entrySet().iterator().next().getKey();
            body.setContentType(contentType);
        }
        return body;
    }

    private RestRequestBody parseSwaggerBody(JsonObject operation) {
        List<JsonObject> parameters = arrayLike(operation.get("parameters"));
        for (JsonObject parameter : parameters) {
            if ("body".equals(string(parameter, "in"))) {
                RestRequestBody body = new RestRequestBody();
                body.setContentType("application/json");
                body.setRequired(booleanValue(parameter, "required", false));
                body.setFlatten(true);
                return body;
            }
        }
        return null;
    }

    private ParameterLocation parameterLocation(String in) {
        if ("path".equals(in)) return ParameterLocation.PATH;
        if ("header".equals(in)) return ParameterLocation.HEADER;
        if ("cookie".equals(in)) return ParameterLocation.COOKIE;
        return ParameterLocation.QUERY;
    }

    private String schemaType(JsonObject schema) {
        String type = string(schema, "type");
        return type != null ? type : "string";
    }

    private String defaultValue(JsonObject parameter, JsonObject schema) {
        String value = string(parameter, "default");
        if (value != null) {
            return value;
        }
        return string(schema, "default");
    }

    private boolean isHttpMethod(String method) {
        return "GET".equals(method)
                || "POST".equals(method)
                || "PUT".equals(method)
                || "PATCH".equals(method)
                || "DELETE".equals(method);
    }

    private String generateToolName(String httpMethod, String path) {
        String raw = httpMethod.toLowerCase(Locale.ROOT) + "_" + path;
        return sanitizeToolName(raw);
    }

    private String sanitizeToolName(String raw) {
        String normalized = raw.replaceAll("[^A-Za-z0-9]+", "_");
        normalized = normalized.replaceAll("_+", "_");
        normalized = normalized.replaceAll("^_|_$", "");
        return normalized.isEmpty() ? "openapi_tool" : normalized;
    }

    private JsonObject object(JsonObject object, String name) {
        if (object == null || !object.has(name) || !object.get(name).isJsonObject()) {
            return null;
        }
        return object.getAsJsonObject(name);
    }

    private String string(JsonObject object, String name) {
        if (object == null || !object.has(name) || object.get(name).isJsonNull()) {
            return null;
        }
        JsonElement element = object.get(name);
        if (!element.isJsonPrimitive()) {
            return null;
        }
        return element.getAsString();
    }

    private boolean booleanValue(JsonObject object, String name, boolean defaultValue) {
        if (object == null || !object.has(name) || object.get(name).isJsonNull()) {
            return defaultValue;
        }
        JsonElement element = object.get(name);
        return element.isJsonPrimitive() ? element.getAsBoolean() : defaultValue;
    }
}
