package io.micromcp.adapter.rest;

import io.micromcp.core.JsonSchema;

/**
 * Describes a single parameter of a REST endpoint.
 */
public class RestParameter {

    private final String name;
    private final String type;
    private final ParameterLocation location;
    private final boolean required;
    private final String defaultValue;
    private final String description;
    private final JsonSchema schema;

    private RestParameter(Builder builder) {
        this.name = builder.name;
        this.type = builder.type;
        this.location = builder.location;
        this.required = builder.required;
        this.defaultValue = builder.defaultValue;
        this.description = builder.description;
        this.schema = builder.schema;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public ParameterLocation getLocation() {
        return location;
    }

    public boolean isRequired() {
        return required;
    }

    public String getDefaultValue() {
        return defaultValue;
    }

    public String getDescription() {
        return description;
    }

    public JsonSchema getSchema() {
        return schema;
    }

    public static final class Builder {
        private String name;
        private String type;
        private ParameterLocation location;
        private boolean required = false;
        private String defaultValue;
        private String description;
        private JsonSchema schema;

        private Builder() {
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder type(String type) {
            this.type = type;
            return this;
        }

        public Builder location(ParameterLocation location) {
            this.location = location;
            return this;
        }

        public Builder required(boolean required) {
            this.required = required;
            return this;
        }

        public Builder defaultValue(String defaultValue) {
            this.defaultValue = defaultValue;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder schema(JsonSchema schema) {
            this.schema = schema;
            return this;
        }

        public RestParameter build() {
            return new RestParameter(this);
        }
    }
}
