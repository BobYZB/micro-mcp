package io.micromcp.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method as an MCP resource reader.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface McpResource {

    /**
     * The resource URI (e.g., "file:///config.json").
     */
    String uri();

    /**
     * Human-readable name of the resource.
     */
    String name();

    /**
     * Optional description of the resource.
     */
    String description() default "";

    /**
     * Optional MIME type of the resource (e.g., "application/json").
     */
    String mimeType() default "";
}
