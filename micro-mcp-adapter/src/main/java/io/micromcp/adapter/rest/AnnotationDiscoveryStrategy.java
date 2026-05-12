package io.micromcp.adapter.rest;

import io.micromcp.adapter.AdapterConfig;
import io.micromcp.core.ToolDefinition;
import io.micromcp.core.annotation.McpExpose;
import io.micromcp.core.annotation.McpIgnore;
import io.micromcp.core.annotation.McpParam;
import io.micromcp.core.annotation.McpTool;
import io.micromcp.core.annotation.McpToolSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Discovers MCP tools by scanning classes annotated with {@code @McpExpose} or
 * {@code @McpToolSource}, reading {@code @McpTool} method annotations to build
 * {@link ToolDefinition} instances backed by {@link RestToolInvoker}.
 */
public class AnnotationDiscoveryStrategy {

    private static final Logger log = LoggerFactory.getLogger(AnnotationDiscoveryStrategy.class);

    /**
     * Scan the given classes and return a list of discovered {@link ToolDefinition} instances.
     *
     * @param classes annotated classes to scan
     * @param config  adapter config (provides baseUrl, timeouts, headers)
     * @return list of discovered tool definitions
     */
    public List<ToolDefinition> discover(List<Class<?>> classes, AdapterConfig config) {
        List<ToolDefinition> tools = new ArrayList<ToolDefinition>();

        for (Class<?> clazz : classes) {
            if (!isDiscoverable(clazz)) {
                continue;
            }

            for (Method method : clazz.getDeclaredMethods()) {
                if (method.isAnnotationPresent(McpIgnore.class)) {
                    continue;
                }

                McpTool toolAnnotation = method.getAnnotation(McpTool.class);
                if (toolAnnotation == null) {
                    continue;
                }

                try {
                    ToolDefinition tool = buildToolDefinition(method, toolAnnotation, config);
                    tools.add(tool);
                    log.debug("Discovered tool: {}", tool.getName());
                } catch (Exception e) {
                    log.warn("Failed to build tool definition for {}.{}: {}",
                            clazz.getSimpleName(), method.getName(), e.getMessage());
                }
            }
        }

        return tools;
    }

    private boolean isDiscoverable(Class<?> clazz) {
        return clazz.isAnnotationPresent(McpExpose.class)
                || clazz.isAnnotationPresent(McpToolSource.class);
    }

    private ToolDefinition buildToolDefinition(Method method, McpTool toolAnnotation,
                                               AdapterConfig config) {
        // Build parameter descriptors from @McpParam annotations
        List<RestParameter> parameters = buildParameters(method);

        RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                .httpMethod("POST") // Default — can be refined via additional annotations later
                .path("/" + toolAnnotation.name().replace("_", "/"))
                .description(toolAnnotation.description())
                .parameters(parameters)
                .build();

        RestToolInvoker invoker = new RestToolInvoker(descriptor, config);

        return ToolDefinition.builder()
                .name(toolAnnotation.name())
                .description(toolAnnotation.description())
                .invoker(invoker)
                .build();
    }

    private List<RestParameter> buildParameters(Method method) {
        List<RestParameter> parameters = new ArrayList<RestParameter>();
        Annotation[][] paramAnnotations = method.getParameterAnnotations();
        Class<?>[] paramTypes = method.getParameterTypes();

        for (int i = 0; i < paramTypes.length; i++) {
            McpParam mcpParam = findMcpParam(paramAnnotations[i]);
            if (mcpParam != null) {
                RestParameter param = RestParameter.builder()
                        .name(mcpParam.name())
                        .type(javaTypeToSchemaType(paramTypes[i]))
                        .location(ParameterLocation.QUERY)
                        .required(mcpParam.required())
                        .description(mcpParam.description().isEmpty() ? null : mcpParam.description())
                        .defaultValue(mcpParam.defaultValue().isEmpty() ? null : mcpParam.defaultValue())
                        .build();
                parameters.add(param);
            }
        }

        return parameters;
    }

    private McpParam findMcpParam(Annotation[] annotations) {
        for (Annotation annotation : annotations) {
            if (annotation instanceof McpParam) {
                return (McpParam) annotation;
            }
        }
        return null;
    }

    private String javaTypeToSchemaType(Class<?> type) {
        if (type == String.class) return "string";
        if (type == int.class || type == Integer.class
                || type == long.class || type == Long.class) return "integer";
        if (type == boolean.class || type == Boolean.class) return "boolean";
        if (type == double.class || type == Double.class
                || type == float.class || type == Float.class) return "number";
        return "string";
    }
}
