package io.micromcp.core;

/**
 * Base exception for all micro-mcp framework errors.
 */
public class McpException extends RuntimeException {

    public McpException(String message) {
        super(message);
    }

    public McpException(String message, Throwable cause) {
        super(message, cause);
    }
}
