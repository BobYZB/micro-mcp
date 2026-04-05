package io.micromcp.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Describes a parameter of an MCP tool method.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface McpParam {

    /**
     * Parameter name as it appears in the MCP tool's input schema.
     */
    String name();

    /**
     * Human-readable description of the parameter.
     */
    String description() default "";

    /**
     * Whether this parameter is required. Defaults to true.
     */
    boolean required() default true;

    /**
     * Optional default value as a string.
     */
    String defaultValue() default "";
}
