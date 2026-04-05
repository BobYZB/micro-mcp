package io.micromcp.core;

/**
 * Thrown when a tool invocation fails.
 */
public class ToolInvocationException extends Exception {

    public ToolInvocationException(String message) {
        super(message);
    }

    public ToolInvocationException(String message, Throwable cause) {
        super(message, cause);
    }
}
