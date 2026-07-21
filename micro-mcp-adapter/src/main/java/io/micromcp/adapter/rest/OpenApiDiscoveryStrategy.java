package io.micromcp.adapter.rest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.micromcp.adapter.AdapterConfig;
import io.micromcp.core.JsonSchema;
import io.micromcp.core.ToolDefinition;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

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
            List<RestParameter> sharedParameters = parseParameters(arrayLike(pathItem.get("parameters")), root);
            for (Map.Entry<String, JsonElement> operationEntry : pathItem.entrySet()) {
                String httpMethod = operationEntry.getKey().toUpperCase(Locale.ROOT);
                if (!isHttpMethod(httpMethod) || !operationEntry.getValue().isJsonObject()) {
                    continue;
                }
                JsonObject operation = operationEntry.getValue().getAsJsonObject();
                tools.add(buildTool(pathEntry.getKey(), httpMethod, operation, sharedParameters, root, config));
            }
        }
        return tools;
    }

    private ToolDefinition buildTool(String path, String httpMethod, JsonObject operation,
                                     List<RestParameter> sharedParameters, JsonObject root, AdapterConfig config) {
        List<RestParameter> parameters = new ArrayList<RestParameter>(sharedParameters);
        parameters.addAll(parseParameters(arrayLike(operation.get("parameters")), root));

        RestRequestBody requestBody = parseOpenApiRequestBody(operation, root);
        RestRequestBody swaggerBody = parseSwaggerBody(operation, root);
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
                .inputSchema(RestInputSchemaBuilder.build(parameters, requestBody))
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

    private List<RestParameter> parseParameters(List<JsonObject> parameterObjects, JsonObject root) {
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
            if (schema == null) {
                schema = parameterObject;
            }
            JsonSchema inputSchema = schemaFromOpenApi(schema, root, string(parameterObject, "description"),
                    new HashSet<String>());
            parameters.add(RestParameter.builder()
                    .name(name)
                    .type(inputSchema.getType())
                    .location(parameterLocation(in))
                    .required(booleanValue(parameterObject, "required", false))
                    .description(string(parameterObject, "description"))
                    .defaultValue(defaultValue(parameterObject, schema))
                    .schema(inputSchema)
                    .build());
        }
        return parameters;
    }

    private RestRequestBody parseOpenApiRequestBody(JsonObject operation, JsonObject root) {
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
            JsonObject mediaType = object(content, contentType);
            if (mediaType != null) {
                body.setSchema(schemaFromOpenApi(object(mediaType, "schema"), root, null, new HashSet<String>()));
            }
        }
        return body;
    }

    private RestRequestBody parseSwaggerBody(JsonObject operation, JsonObject root) {
        List<JsonObject> parameters = arrayLike(operation.get("parameters"));
        for (JsonObject parameter : parameters) {
            if ("body".equals(string(parameter, "in"))) {
                RestRequestBody body = new RestRequestBody();
                body.setContentType("application/json");
                body.setRequired(booleanValue(parameter, "required", false));
                body.setFlatten(true);
                body.setSchema(schemaFromOpenApi(object(parameter, "schema"), root,
                        string(parameter, "description"), new HashSet<String>()));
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

    private String defaultValue(JsonObject parameter, JsonObject schema) {
        String value = string(parameter, "default");
        if (value != null) {
            return value;
        }
        return string(schema, "default");
    }

    private JsonSchema schemaFromOpenApi(JsonObject schema, JsonObject root, String overrideDescription,
                                         Set<String> seenRefs) {
        if (schema == null) {
            return JsonSchema.string(overrideDescription);
        }

        String ref = string(schema, "$ref");
        if (ref != null) {
            if (seenRefs.contains(ref)) {
                return JsonSchema.object().description(overrideDescription).build();
            }
            JsonObject resolved = resolveLocalRef(root, ref);
            if (resolved != null) {
                seenRefs.add(ref);
                JsonSchema resolvedSchema = schemaFromOpenApi(resolved, root, overrideDescription, seenRefs);
                seenRefs.remove(ref);
                return applyDefault(resolvedSchema, schema);
            }
        }

        String description = overrideDescription != null ? overrideDescription : string(schema, "description");
        String type = string(schema, "type");
        if (type == null && object(schema, "properties") != null) {
            type = "object";
        }
        if (type == null && object(schema, "items") != null) {
            type = "array";
        }
        if (type == null) {
            type = "string";
        }

        JsonSchema result;
        if (schema.has("enum") && schema.get("enum").isJsonArray()) {
            List<String> values = new ArrayList<String>();
            for (JsonElement value : schema.getAsJsonArray("enum")) {
                if (!value.isJsonNull()) {
                    values.add(value.getAsString());
                }
            }
            result = values.isEmpty()
                    ? RestInputSchemaBuilder.schemaForType(type, description)
                    : JsonSchema.enumOf(values, description);
        } else if ("object".equals(type)) {
            JsonSchema.ObjectBuilder builder = JsonSchema.object().description(description);
            JsonObject properties = object(schema, "properties");
            if (properties != null) {
                for (Map.Entry<String, JsonElement> entry : properties.entrySet()) {
                    if (entry.getValue().isJsonObject()) {
                        builder.property(entry.getKey(),
                                schemaFromOpenApi(entry.getValue().getAsJsonObject(), root, null, seenRefs));
                    }
                }
            }
            if (schema.has("required") && schema.get("required").isJsonArray()) {
                for (JsonElement required : schema.getAsJsonArray("required")) {
                    if (!required.isJsonNull()) {
                        builder.required(required.getAsString());
                    }
                }
            }
            result = builder.build();
        } else if ("array".equals(type)) {
            JsonSchema items = schemaFromOpenApi(object(schema, "items"), root, null, seenRefs);
            result = JsonSchema.array(items, description);
        } else {
            result = RestInputSchemaBuilder.schemaForType(type, description);
        }

        return applyDefault(result, schema);
    }

    private JsonSchema applyDefault(JsonSchema schema, JsonObject source) {
        Object defaultValue = defaultObject(source == null ? null : source.get("default"));
        return defaultValue == null ? schema : schema.withDefaultValue(defaultValue);
    }

    private Object defaultObject(JsonElement element) {
        if (element == null || element.isJsonNull() || !element.isJsonPrimitive()) {
            return null;
        }
        if (element.getAsJsonPrimitive().isBoolean()) {
            return Boolean.valueOf(element.getAsBoolean());
        }
        if (element.getAsJsonPrimitive().isNumber()) {
            return element.getAsNumber();
        }
        return element.getAsString();
    }

    private JsonObject resolveLocalRef(JsonObject root, String ref) {
        if (root == null || ref == null || !ref.startsWith("#/")) {
            return null;
        }
        JsonElement current = root;
        String[] parts = ref.substring(2).split("/");
        for (String rawPart : parts) {
            if (current == null || !current.isJsonObject()) {
                return null;
            }
            String part = rawPart.replace("~1", "/").replace("~0", "~");
            JsonObject currentObject = current.getAsJsonObject();
            if (!currentObject.has(part)) {
                return null;
            }
            current = currentObject.get(part);
        }
        return current != null && current.isJsonObject() ? current.getAsJsonObject() : null;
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
