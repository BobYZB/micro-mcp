package io.micromcp.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a JSON Schema definition for tool input parameters.
 */
public final class JsonSchema {

    private final String type;
    private final String description;
    private final Map<String, JsonSchema> properties;
    private final List<String> required;
    private final List<String> enumValues;
    private final JsonSchema items;
    private final Object defaultValue;

    private JsonSchema(Builder builder) {
        this.type = builder.type;
        this.description = builder.description;
        this.properties = builder.properties.isEmpty()
                ? Collections.<String, JsonSchema>emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<String, JsonSchema>(builder.properties));
        this.required = builder.required.isEmpty()
                ? Collections.<String>emptyList()
                : Collections.unmodifiableList(new ArrayList<String>(builder.required));
        this.enumValues = builder.enumValues == null
                ? null
                : Collections.unmodifiableList(new ArrayList<String>(builder.enumValues));
        this.items = builder.items;
        this.defaultValue = builder.defaultValue;
    }

    // --- Factory methods ---

    public static JsonSchema string(String description) {
        return new Builder("string").description(description).buildInternal();
    }

    public static JsonSchema number(String description) {
        return new Builder("number").description(description).buildInternal();
    }

    public static JsonSchema integer(String description) {
        return new Builder("integer").description(description).buildInternal();
    }

    public static JsonSchema bool(String description) {
        return new Builder("boolean").description(description).buildInternal();
    }

    public static JsonSchema array(JsonSchema items, String description) {
        return new Builder("array").description(description).items(items).buildInternal();
    }

    public static JsonSchema enumOf(List<String> values, String description) {
        if (values == null || values.isEmpty()) {
            throw new IllegalArgumentException("Enum values cannot be null or empty");
        }
        Builder b = new Builder("string").description(description);
        b.enumValues = new ArrayList<String>(values);
        return b.buildInternal();
    }

    public JsonSchema withDefaultValue(Object defaultValue) {
        Builder b = copyBuilder();
        b.defaultValue = defaultValue;
        return b.buildInternal();
    }

    public static ObjectBuilder object() {
        return new ObjectBuilder();
    }

    // --- Getters ---

    public String getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public Map<String, JsonSchema> getProperties() {
        return properties;
    }

    public List<String> getRequired() {
        return required;
    }

    public List<String> getEnumValues() {
        return enumValues;
    }

    public JsonSchema getItems() {
        return items;
    }

    public Object getDefaultValue() {
        return defaultValue;
    }

    private Builder copyBuilder() {
        Builder b = new Builder(type);
        b.description = description;
        b.properties.putAll(properties);
        b.required.addAll(required);
        b.enumValues = enumValues == null ? null : new ArrayList<String>(enumValues);
        b.items = items;
        b.defaultValue = defaultValue;
        return b;
    }

    // --- Builder for object type ---

    public static final class ObjectBuilder {

        private final Map<String, JsonSchema> properties = new LinkedHashMap<String, JsonSchema>();
        private final List<String> required = new ArrayList<String>();
        private String description;

        public ObjectBuilder property(String name, JsonSchema schema) {
            properties.put(name, schema);
            return this;
        }

        public ObjectBuilder required(String name) {
            required.add(name);
            return this;
        }

        public ObjectBuilder description(String description) {
            this.description = description;
            return this;
        }

        public JsonSchema build() {
            Builder b = new Builder("object");
            b.description = description;
            b.properties.putAll(properties);
            b.required.addAll(required);
            return b.buildInternal();
        }
    }

    // --- Internal builder ---

    private static final class Builder {

        private final String type;
        private String description;
        private final Map<String, JsonSchema> properties = new LinkedHashMap<String, JsonSchema>();
        private final List<String> required = new ArrayList<String>();
        private List<String> enumValues;
        private JsonSchema items;
        private Object defaultValue;

        private Builder(String type) {
            this.type = type;
        }

        private Builder description(String description) {
            this.description = description;
            return this;
        }

        private Builder items(JsonSchema items) {
            this.items = items;
            return this;
        }

        private JsonSchema buildInternal() {
            return new JsonSchema(this);
        }
    }
}
