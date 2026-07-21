package io.micromcp.core;

/**
 * Describes an MCP resource template.
 */
public final class ResourceTemplateDefinition {

    private final String uriTemplate;
    private final String name;
    private final String description;
    private final String mimeType;

    private ResourceTemplateDefinition(Builder builder) {
        this.uriTemplate = builder.uriTemplate;
        this.name = builder.name;
        this.description = builder.description;
        this.mimeType = builder.mimeType;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getUriTemplate() {
        return uriTemplate;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getMimeType() {
        return mimeType;
    }

    public static final class Builder {

        private String uriTemplate;
        private String name;
        private String description;
        private String mimeType;

        private Builder() {
        }

        public Builder uriTemplate(String uriTemplate) {
            this.uriTemplate = uriTemplate;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder mimeType(String mimeType) {
            this.mimeType = mimeType;
            return this;
        }

        public ResourceTemplateDefinition build() {
            if (uriTemplate == null || uriTemplate.isEmpty()) {
                throw new IllegalArgumentException("ResourceTemplateDefinition uriTemplate cannot be null or empty");
            }
            if (name == null) {
                throw new IllegalArgumentException("ResourceTemplateDefinition name cannot be null");
            }
            return new ResourceTemplateDefinition(this);
        }
    }
}
