package io.micromcp.core;

public class ResourceDefinition {
    private String uri;
    private String name;
    private String description;
    private String mimeType;
    private ResourceReader reader;

    public ResourceDefinition() {
    }

    public String getUri() {
        return uri;
    }

    public void setUri(String uri) {
        this.uri = uri;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public ResourceReader getReader() {
        return reader;
    }

    public void setReader(ResourceReader reader) {
        this.reader = reader;
    }
}
