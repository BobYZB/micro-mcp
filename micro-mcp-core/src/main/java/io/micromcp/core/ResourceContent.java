package io.micromcp.core;

/**
 * Represents the result of reading a resource.
 */
public final class ResourceContent {

    private final String uri;
    private final String mimeType;
    private final String text;
    private final String blob;

    private ResourceContent(String uri, String mimeType, String text, String blob) {
        this.uri = uri;
        this.mimeType = mimeType;
        this.text = text;
        this.blob = blob;
    }

    public static ResourceContent text(String uri, String text) {
        if (uri == null) {
            throw new IllegalArgumentException("uri cannot be null");
        }
        return new ResourceContent(uri, null, text, null);
    }

    public static ResourceContent text(String uri, String mimeType, String text) {
        if (uri == null) {
            throw new IllegalArgumentException("uri cannot be null");
        }
        return new ResourceContent(uri, mimeType, text, null);
    }

    public static ResourceContent blob(String uri, String mimeType, String blob) {
        if (uri == null) {
            throw new IllegalArgumentException("uri cannot be null");
        }
        return new ResourceContent(uri, mimeType, null, blob);
    }

    public String getUri() {
        return uri;
    }

    public String getMimeType() {
        return mimeType;
    }

    public String getText() {
        return text;
    }

    public String getBlob() {
        return blob;
    }
}
