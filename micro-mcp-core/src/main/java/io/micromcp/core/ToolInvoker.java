package io.micromcp.core;

import java.util.Map;

/**
 * Functional interface for invoking an MCP tool.
 */
public interface ToolInvoker {

    /**
     * Invokes the tool with the given arguments and invocation context.
     *
     * @param arguments       tool input arguments (matches the tool's inputSchema)
     * @param context         invocation context for progress reporting
     * @return                the tool result
     * @throws ToolInvocationException if the invocation fails
     */
    ToolResult invoke(Map<String, Object> arguments, InvocationContext context)
            throws ToolInvocationException;
}
