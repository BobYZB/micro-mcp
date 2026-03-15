package io.micromcp.core;

public class ResourceReadException extends McpException {
    public ResourceReadException(String message) {
        super(message);
    }

    public ResourceReadException(String message, Throwable cause) {
        super(message, cause);
    }
}
