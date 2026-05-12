package io.micromcp.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Describes an MCP tool: its name, description, input schema, invoker, and tags.
 */
public final class ToolDefinition {

    private final String name;
    private final String description;
    private final JsonSchema inputSchema;
    private final ToolInvoker invoker;
    private final List<String> tags;

    private ToolDefinition(Builder builder) {
        this.name = builder.name;
        this.description = builder.description;
        this.inputSchema = builder.inputSchema;
        this.invoker = builder.invoker;
        this.tags = builder.tags.isEmpty()
                ? Collections.<String>emptyList()
                : Collections.unmodifiableList(new ArrayList<String>(builder.tags));
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public JsonSchema getInputSchema() {
        return inputSchema;
    }

    public ToolInvoker getInvoker() {
        return invoker;
    }

    public List<String> getTags() {
        return tags;
    }

    public static final class Builder {

        private String name;
        private String description;
        private JsonSchema inputSchema;
        private ToolInvoker invoker;
        private List<String> tags = new ArrayList<String>();

        private Builder() {
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder inputSchema(JsonSchema inputSchema) {
            this.inputSchema = inputSchema;
            return this;
        }

        public Builder invoker(ToolInvoker invoker) {
            this.invoker = invoker;
            return this;
        }

        public Builder tags(List<String> tags) {
            this.tags = new ArrayList<String>(tags);
            return this;
        }

        public ToolDefinition build() {
            if (name == null || name.isEmpty()) {
                throw new IllegalArgumentException("ToolDefinition name cannot be null or empty");
            }
            if (description == null) {
                throw new IllegalArgumentException("ToolDefinition description cannot be null");
            }
            return new ToolDefinition(this);
        }
    }
}
