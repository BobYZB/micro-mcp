package io.micromcp.core;

/**
 * Describes an MCP resource: its URI, name, MIME type, and reader.
 */
public final class ResourceDefinition {

    private final String uri;
    private final String name;
    private final String description;
    private final String mimeType;
    private final ResourceReader reader;

    private ResourceDefinition(Builder builder) {
        this.uri = builder.uri;
        this.name = builder.name;
        this.description = builder.description;
        this.mimeType = builder.mimeType;
        this.reader = builder.reader;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getUri() {
        return uri;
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

    public ResourceReader getReader() {
        return reader;
    }

    public static final class Builder {

        private String uri;
        private String name;
        private String description;
        private String mimeType;
        private ResourceReader reader;

        private Builder() {
        }

        public Builder uri(String uri) {
            this.uri = uri;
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

        public Builder reader(ResourceReader reader) {
            this.reader = reader;
            return this;
        }

        public ResourceDefinition build() {
            if (uri == null || uri.isEmpty()) {
                throw new IllegalArgumentException("ResourceDefinition uri cannot be null or empty");
            }
            if (name == null) {
                throw new IllegalArgumentException("ResourceDefinition name cannot be null");
            }
            return new ResourceDefinition(this);
        }
    }
}
