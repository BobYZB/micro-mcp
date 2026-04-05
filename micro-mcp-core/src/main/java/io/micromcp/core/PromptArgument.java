package io.micromcp.core;

/**
 * A single argument definition for a prompt template.
 */
public final class PromptArgument {

    private final String name;
    private final String description;
    private final boolean required;

    private PromptArgument(Builder builder) {
        this.name = builder.name;
        this.description = builder.description;
        this.required = builder.required;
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

    public boolean isRequired() {
        return required;
    }

    public static final class Builder {

        private String name;
        private String description;
        private boolean required = false;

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

        public Builder required(boolean required) {
            this.required = required;
            return this;
        }

        public PromptArgument build() {
            if (name == null) {
                throw new IllegalArgumentException("PromptArgument name cannot be null");
            }
            return new PromptArgument(this);
        }
    }
}
