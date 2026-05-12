package io.micromcp.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Zero-code annotation: automatically exposes all REST endpoints in the
 * annotated class as MCP tools. Use {@link McpIgnore} to exclude specific methods.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface McpExpose {
}
