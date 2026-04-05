package io.micromcp.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Describes an MCP prompt template: its name, description, arguments, and renderer.
 */
public final class PromptDefinition {

    private final String name;
    private final String description;
    private final List<PromptArgument> arguments;
    private final PromptRenderer renderer;

    private PromptDefinition(Builder builder) {
        this.name = builder.name;
        this.description = builder.description;
        this.arguments = builder.arguments.isEmpty()
                ? Collections.<PromptArgument>emptyList()
                : Collections.unmodifiableList(new ArrayList<PromptArgument>(builder.arguments));
        this.renderer = builder.renderer;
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

    public List<PromptArgument> getArguments() {
        return arguments;
    }

    public PromptRenderer getRenderer() {
        return renderer;
    }

    public static final class Builder {

        private String name;
        private String description;
        private List<PromptArgument> arguments = new ArrayList<PromptArgument>();
        private PromptRenderer renderer;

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

        public Builder arguments(List<PromptArgument> arguments) {
            this.arguments = new ArrayList<PromptArgument>(arguments);
            return this;
        }

        public Builder renderer(PromptRenderer renderer) {
            this.renderer = renderer;
            return this;
        }

        public PromptDefinition build() {
            if (name == null) {
                throw new IllegalArgumentException("PromptDefinition name cannot be null");
            }
            if (description == null) {
                throw new IllegalArgumentException("PromptDefinition description cannot be null");
            }
            return new PromptDefinition(this);
        }
    }
}
