package io.micromcp.adapter.rest;

import io.micromcp.core.JsonSchema;

/**
 * Describes the request body of a REST endpoint.
 */
public class RestRequestBody {

    private String contentType = "application/json";
    private JsonSchema schema;
    private boolean required = false;
    private boolean flatten = false;

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public JsonSchema getSchema() {
        return schema;
    }

    public void setSchema(JsonSchema schema) {
        this.schema = schema;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public boolean isFlatten() {
        return flatten;
    }

    public void setFlatten(boolean flatten) {
        this.flatten = flatten;
    }
}
