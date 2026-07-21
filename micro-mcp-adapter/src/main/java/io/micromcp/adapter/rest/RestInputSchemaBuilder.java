package io.micromcp.adapter.rest;

import io.micromcp.core.JsonSchema;

import java.util.List;

/**
 * Builds the MCP tool input schema for REST-backed tools.
 */
final class RestInputSchemaBuilder {

    private RestInputSchemaBuilder() {
    }

    static JsonSchema build(List<RestParameter> parameters, RestRequestBody requestBody) {
        JsonSchema.ObjectBuilder builder = JsonSchema.object();

        if (parameters != null) {
            for (RestParameter parameter : parameters) {
                JsonSchema schema = parameter.getSchema();
                if (schema == null) {
                    schema = schemaForType(parameter.getType(), parameter.getDescription());
                }
                if (parameter.getDefaultValue() != null && schema.getDefaultValue() == null) {
                    schema = schema.withDefaultValue(parameter.getDefaultValue());
                }
                builder.property(parameter.getName(), schema);
                if (parameter.isRequired()) {
                    builder.required(parameter.getName());
                }
            }
        }

        if (requestBody != null && requestBody.getSchema() != null) {
            addRequestBodySchema(builder, requestBody);
        }

        return builder.build();
    }

    static JsonSchema schemaForType(String type, String description) {
        if ("integer".equals(type)) {
            return JsonSchema.integer(description);
        }
        if ("number".equals(type)) {
            return JsonSchema.number(description);
        }
        if ("boolean".equals(type)) {
            return JsonSchema.bool(description);
        }
        if ("array".equals(type)) {
            return JsonSchema.array(JsonSchema.string(null), description);
        }
        if ("object".equals(type)) {
            return JsonSchema.object().description(description).build();
        }
        return JsonSchema.string(description);
    }

    private static void addRequestBodySchema(JsonSchema.ObjectBuilder builder, RestRequestBody requestBody) {
        JsonSchema bodySchema = requestBody.getSchema();
        if (requestBody.isFlatten()
                && "object".equals(bodySchema.getType())
                && !bodySchema.getProperties().isEmpty()) {
            for (String name : bodySchema.getProperties().keySet()) {
                builder.property(name, bodySchema.getProperties().get(name));
            }
            for (String requiredName : bodySchema.getRequired()) {
                builder.required(requiredName);
            }
            return;
        }

        builder.property("body", bodySchema);
        if (requestBody.isRequired()) {
            builder.required("body");
        }
    }
}
