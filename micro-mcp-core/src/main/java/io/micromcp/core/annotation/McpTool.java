package io.micromcp.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method as an MCP tool endpoint.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface McpTool {

    /**
     * The unique tool name (e.g., "users_list").
     */
    String name();

    /**
     * Human-readable description of what the tool does.
     */
    String description();

    /**
     * Optional tags for categorizing the tool.
     */
    String[] tags() default {};
}
