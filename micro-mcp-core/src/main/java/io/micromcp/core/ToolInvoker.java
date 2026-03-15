package io.micromcp.core;

import java.util.Map;

@FunctionalInterface
public interface ToolInvoker {
    ToolResult invoke(Map<String, Object> arguments) throws ToolInvocationException;
}
