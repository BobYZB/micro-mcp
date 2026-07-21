package io.micromcp.core;

/**
 * Represents a single content item in a tool result or prompt message.
 * Type is one of: "text", "image", "resource".
 */
public final class ContentItem {

    private final String type;
    private final String text;
    private final String mimeType;
    private final String data;
    private final String uri;

    private ContentItem(String type, String text, String mimeType, String data, String uri) {
        this.type = type;
        this.text = text;
        this.mimeType = mimeType;
        this.data = data;
        this.uri = uri;
    }

    public static ContentItem text(String text) {
        if (text == null) {
            throw new IllegalArgumentException("text cannot be null");
        }
        return new ContentItem("text", text, null, null, null);
    }

    public static ContentItem text(String text, String mimeType) {
        if (text == null) {
            throw new IllegalArgumentException("text cannot be null");
        }
        return new ContentItem("text", text, mimeType, null, null);
    }

    public static ContentItem image(String mimeType, String data) {
        if (mimeType == null) {
            throw new IllegalArgumentException("mimeType cannot be null");
        }
        if (data == null) {
            throw new IllegalArgumentException("data cannot be null");
        }
        return new ContentItem("image", null, mimeType, data, null);
    }

    public static ContentItem resource(String uri) {
        if (uri == null) {
            throw new IllegalArgumentException("uri cannot be null");
        }
        return new ContentItem("resource", null, null, null, uri);
    }

    public String getType() {
        return type;
    }

    public String getText() {
        return text;
    }

    public String getMimeType() {
        return mimeType;
    }

    public String getData() {
        return data;
    }

    public String getUri() {
        return uri;
    }
}
