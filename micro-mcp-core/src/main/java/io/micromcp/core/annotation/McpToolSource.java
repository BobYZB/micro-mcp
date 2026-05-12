package io.micromcp.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a class as containing MCP tool definitions.
 * Methods annotated with {@link McpTool} within this class will be registered as MCP tools.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface McpToolSource {

    /**
     * Optional namespace prefix applied to all tool names in this class.
     */
    String namespace() default "";
}
