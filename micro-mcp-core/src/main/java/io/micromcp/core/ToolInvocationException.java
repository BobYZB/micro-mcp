package io.micromcp.core;

public class ToolInvocationException extends McpException {
    public ToolInvocationException(String message) {
        super(message);
    }

    public ToolInvocationException(String message, Throwable cause) {
        super(message, cause);
    }
}
