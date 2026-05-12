package io.micromcp.core;

/**
 * Thrown when a resource read operation fails.
 */
public class ResourceReadException extends Exception {

    public ResourceReadException(String message) {
        super(message);
    }

    public ResourceReadException(String message, Throwable cause) {
        super(message, cause);
    }
}
