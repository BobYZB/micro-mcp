package io.micromcp.adapter.rest;

import io.micromcp.adapter.AdapterConfig;
import io.micromcp.core.ContentItem;
import io.micromcp.core.JsonSchema;
import io.micromcp.core.PromptArgument;
import io.micromcp.core.PromptDefinition;
import io.micromcp.core.PromptMessage;
import io.micromcp.core.PromptResult;
import io.micromcp.core.ResourceContent;
import io.micromcp.core.ResourceDefinition;
import io.micromcp.core.ResourceReadException;
import io.micromcp.core.ToolDefinition;
import io.micromcp.core.annotation.McpExpose;
import io.micromcp.core.annotation.McpIgnore;
import io.micromcp.core.annotation.McpParam;
import io.micromcp.core.annotation.McpPrompt;
import io.micromcp.core.annotation.McpResource;
import io.micromcp.core.annotation.McpResourceSource;
import io.micromcp.core.annotation.McpTool;
import io.micromcp.core.annotation.McpToolSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
        Set<String> toolNames = new HashSet<String>();

        for (Class<?> clazz : classes) {
            if (!isDiscoverable(clazz)) {
                continue;
            }

            boolean autoExpose = clazz.isAnnotationPresent(McpExpose.class);

            for (Method method : clazz.getDeclaredMethods()) {
                if (method.isAnnotationPresent(McpIgnore.class)) {
                    continue;
                }

                try {
                    ToolDefinition tool = null;
                    McpTool toolAnnotation = method.getAnnotation(McpTool.class);
                    if (toolAnnotation != null) {
                        tool = buildToolDefinition(clazz, method, toolAnnotation, config);
                    } else if (autoExpose && isAutoExposable(method)) {
                        tool = buildAutoToolDefinition(clazz, method, config);
                    }

                    if (tool == null) {
                        continue;
                    }
                    if (toolNames.contains(tool.getName())) {
                        log.warn("Skipping duplicate tool name: {}", tool.getName());
                        continue;
                    }
                    toolNames.add(tool.getName());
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

    public List<ResourceDefinition> discoverResources(List<Class<?>> classes) {
        List<ResourceDefinition> resources = new ArrayList<ResourceDefinition>();
        Set<String> resourceUris = new HashSet<String>();

        for (Class<?> clazz : classes) {
            if (!clazz.isAnnotationPresent(McpResourceSource.class)) {
                continue;
            }

            Object instance = instantiate(clazz);
            for (Method method : clazz.getDeclaredMethods()) {
                if (method.isAnnotationPresent(McpIgnore.class)) {
                    continue;
                }
                McpResource resource = method.getAnnotation(McpResource.class);
                if (resource == null) {
                    continue;
                }
                if (resourceUris.contains(resource.uri())) {
                    log.warn("Skipping duplicate resource URI: {}", resource.uri());
                    continue;
                }
                method.setAccessible(true);
                resourceUris.add(resource.uri());
                resources.add(buildResourceDefinition(instance, method, resource));
            }
        }

        return resources;
    }

    public List<PromptDefinition> discoverPrompts(List<Class<?>> classes) {
        List<PromptDefinition> prompts = new ArrayList<PromptDefinition>();
        Set<String> promptNames = new HashSet<String>();

        for (Class<?> clazz : classes) {
            Object instance = instantiate(clazz);
            for (Method method : clazz.getDeclaredMethods()) {
                if (method.isAnnotationPresent(McpIgnore.class)) {
                    continue;
                }
                McpPrompt prompt = method.getAnnotation(McpPrompt.class);
                if (prompt == null) {
                    continue;
                }
                if (promptNames.contains(prompt.name())) {
                    log.warn("Skipping duplicate prompt name: {}", prompt.name());
                    continue;
                }
                method.setAccessible(true);
                promptNames.add(prompt.name());
                prompts.add(buildPromptDefinition(instance, method, prompt));
            }
        }

        return prompts;
    }

    private boolean isDiscoverable(Class<?> clazz) {
        return clazz.isAnnotationPresent(McpExpose.class)
                || clazz.isAnnotationPresent(McpToolSource.class);
    }

    private ResourceDefinition buildResourceDefinition(Object instance, Method method, McpResource resource) {
        return ResourceDefinition.builder()
                .uri(resource.uri())
                .name(resource.name())
                .description(resource.description().isEmpty() ? null : resource.description())
                .mimeType(resource.mimeType().isEmpty() ? null : resource.mimeType())
                .reader(uri -> readResource(instance, method, resource, uri))
                .build();
    }

    private ResourceContent readResource(Object instance, Method method, McpResource resource, String uri)
            throws ResourceReadException {
        try {
            Object value;
            if (method.getParameterTypes().length == 0) {
                value = method.invoke(instance);
            } else if (method.getParameterTypes().length == 1) {
                value = method.invoke(instance, uri);
            } else {
                throw new ResourceReadException("Resource method must have zero parameters or one URI parameter");
            }
            if (value instanceof ResourceContent) {
                return (ResourceContent) value;
            }
            return ResourceContent.text(uri,
                    resource.mimeType().isEmpty() ? null : resource.mimeType(),
                    value == null ? "" : String.valueOf(value));
        } catch (InvocationTargetException e) {
            throw new ResourceReadException("Failed to read resource: " + e.getTargetException().getMessage(),
                    e.getTargetException());
        } catch (Exception e) {
            if (e instanceof ResourceReadException) {
                throw (ResourceReadException) e;
            }
            throw new ResourceReadException("Failed to read resource: " + e.getMessage(), e);
        }
    }

    private PromptDefinition buildPromptDefinition(Object instance, Method method, McpPrompt prompt) {
        final List<PromptArgument> arguments = buildPromptArguments(method);
        return PromptDefinition.builder()
                .name(prompt.name())
                .description(prompt.description())
                .arguments(arguments)
                .renderer(input -> renderPrompt(instance, method, prompt, arguments, input))
                .build();
    }

    private List<PromptArgument> buildPromptArguments(Method method) {
        Annotation[][] paramAnnotations = method.getParameterAnnotations();
        List<PromptArgument> arguments = new ArrayList<PromptArgument>();
        for (int i = 0; i < paramAnnotations.length; i++) {
            McpParam param = findMcpParam(paramAnnotations[i]);
            if (param == null) {
                continue;
            }
            arguments.add(PromptArgument.builder()
                    .name(param.name().isEmpty() ? "arg" + i : param.name())
                    .description(param.description().isEmpty() ? null : param.description())
                    .required(param.required())
                    .build());
        }
        return arguments;
    }

    private PromptResult renderPrompt(Object instance, Method method, McpPrompt prompt,
                                      List<PromptArgument> arguments, Map<String, String> input) {
        try {
            Object value;
            if (method.getParameterTypes().length == 1
                    && Map.class.isAssignableFrom(method.getParameterTypes()[0])
                    && arguments.isEmpty()) {
                value = method.invoke(instance, input);
            } else {
                value = method.invoke(instance, buildPromptInvocationArguments(method, arguments, input));
            }
            if (value instanceof PromptResult) {
                return (PromptResult) value;
            }
            return PromptResult.of(prompt.description(),
                    Collections.singletonList(PromptMessage.user(
                            ContentItem.text(value == null ? "" : String.valueOf(value)))));
        } catch (InvocationTargetException e) {
            throw new IllegalArgumentException("Failed to render prompt: "
                    + e.getTargetException().getMessage(), e.getTargetException());
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to render prompt: " + e.getMessage(), e);
        }
    }

    private Object[] buildPromptInvocationArguments(Method method, List<PromptArgument> arguments,
                                                    Map<String, String> input) {
        Object[] values = new Object[method.getParameterTypes().length];
        for (int i = 0; i < values.length; i++) {
            if (i < arguments.size()) {
                values[i] = input.get(arguments.get(i).getName());
            }
        }
        return values;
    }

    private Object instantiate(Class<?> clazz) {
        try {
            return clazz.getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to instantiate " + clazz.getName(), e);
        }
    }

    private ToolDefinition buildToolDefinition(Class<?> clazz, Method method, McpTool toolAnnotation,
                                               AdapterConfig config) {
        // Build parameter descriptors from @McpParam annotations
        List<RestParameter> parameters = buildParameters(method);
        RestRequestBody requestBody = buildRequestBody(method);
        String toolName = buildToolName(clazz, toolAnnotation);

        RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                .httpMethod(resolveHttpMethod(method))
                .path(resolvePath(clazz, method, toolName))
                .description(toolAnnotation.description())
                .parameters(parameters)
                .requestBody(requestBody)
                .build();

        RestToolInvoker invoker = new RestToolInvoker(descriptor, config);

        return ToolDefinition.builder()
                .name(toolName)
                .description(toolAnnotation.description())
                .inputSchema(RestInputSchemaBuilder.build(parameters, requestBody))
                .invoker(invoker)
                .build();
    }

    private List<RestParameter> buildParameters(Method method) {
        List<RestParameter> parameters = new ArrayList<RestParameter>();
        Annotation[][] paramAnnotations = method.getParameterAnnotations();
        Class<?>[] paramTypes = method.getParameterTypes();

        for (int i = 0; i < paramTypes.length; i++) {
            if (findAnnotationBySimpleName(paramAnnotations[i], "RequestBody") != null) {
                continue;
            }
            McpParam mcpParam = findMcpParam(paramAnnotations[i]);
            Annotation restParam = findRestParameterAnnotation(paramAnnotations[i]);
            if (mcpParam == null && restParam == null) {
                continue;
            }
            String description = mcpParam != null && !mcpParam.description().isEmpty()
                    ? mcpParam.description() : null;
            parameters.add(RestParameter.builder()
                    .name(resolveParameterName(mcpParam, restParam, i))
                    .type(javaTypeToSchemaType(paramTypes[i]))
                    .location(resolveParameterLocation(restParam))
                    .required(resolveRequired(mcpParam, restParam))
                    .description(description)
                    .defaultValue(resolveDefaultValue(mcpParam, restParam))
                    .schema(schemaForJavaType(paramTypes[i], description, new HashSet<Class<?>>()))
                    .build());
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

    private RestRequestBody buildRequestBody(Method method) {
        Annotation[][] paramAnnotations = method.getParameterAnnotations();
        Class<?>[] paramTypes = method.getParameterTypes();
        for (int i = 0; i < paramAnnotations.length; i++) {
            Annotation[] annotations = paramAnnotations[i];
            Annotation requestBody = findAnnotationBySimpleName(annotations, "RequestBody");
            if (requestBody != null) {
                RestRequestBody body = new RestRequestBody();
                body.setContentType("application/json");
                body.setRequired(resolveBooleanAttribute(requestBody, "required", true));
                body.setFlatten(shouldFlattenRequestBody(paramTypes[i]));
                body.setSchema(schemaForJavaType(paramTypes[i], null, new HashSet<Class<?>>()));
                return body;
            }
        }
        return null;
    }

    private boolean shouldFlattenRequestBody(Class<?> type) {
        if (type == null
                || type.isPrimitive()
                || type == String.class
                || type.isEnum()
                || type.isArray()
                || Collection.class.isAssignableFrom(type)
                || Map.class.isAssignableFrom(type)
                || type == Object.class) {
            return false;
        }
        for (Field field : type.getDeclaredFields()) {
            int modifiers = field.getModifiers();
            if (field.isSynthetic()
                    || Modifier.isStatic(modifiers)
                    || Modifier.isTransient(modifiers)) {
                continue;
            }
            if (!isFlatFieldType(field.getType())) {
                return false;
            }
        }
        return true;
    }

    private boolean isFlatFieldType(Class<?> type) {
        if (type.isPrimitive()) {
            return true;
        }
        if (type == String.class || type == Character.class || type == char.class) {
            return true;
        }
        if (Number.class.isAssignableFrom(type)) {
            return true;
        }
        if (type == Boolean.class || type == boolean.class) {
            return true;
        }
        return type.isEnum();
    }

    private String buildToolName(Class<?> clazz, McpTool toolAnnotation) {
        return applyNamespace(toolAnnotation.name(), clazz);
    }

    private String applyNamespace(String name, Class<?> clazz) {
        McpToolSource source = clazz.getAnnotation(McpToolSource.class);
        if (source != null && source.namespace() != null && !source.namespace().isEmpty()) {
            return source.namespace() + "_" + name;
        }
        return name;
    }

    private boolean isAutoExposable(Method method) {
        int modifiers = method.getModifiers();
        if (!Modifier.isPublic(modifiers)
                || Modifier.isStatic(modifiers)
                || method.isSynthetic()
                || method.isBridge()) {
            return false;
        }
        Annotation[] annotations = method.getAnnotations();
        if (findAnnotationBySimpleName(annotations, "GET", "POST", "PUT", "PATCH", "DELETE") != null) {
            return true;
        }
        Annotation requestMapping = findAnnotationBySimpleName(annotations, "RequestMapping");
        if (requestMapping != null) {
            String methodValue = firstStringAttribute(requestMapping, "method");
            return methodValue != null && !methodValue.isEmpty();
        }
        return findAnnotationBySimpleName(annotations,
                "GetMapping", "PostMapping", "PutMapping", "PatchMapping", "DeleteMapping") != null;
    }

    private ToolDefinition buildAutoToolDefinition(Class<?> clazz, Method method, AdapterConfig config) {
        String httpMethod = resolveHttpMethod(method);
        String rawPath = resolveRawPath(clazz, method);
        String baseName = RestToolNameGenerator.generate(httpMethod, rawPath);
        String toolName = applyNamespace(baseName, clazz);
        String path = rawPath.isEmpty() ? "/" + toolName.replace('_', '/') : rawPath;
        String description = httpMethod + " " + path;

        List<RestParameter> parameters = buildParameters(method);
        RestRequestBody requestBody = buildRequestBody(method);

        RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                .httpMethod(httpMethod)
                .path(path)
                .description(description)
                .parameters(parameters)
                .requestBody(requestBody)
                .build();

        return ToolDefinition.builder()
                .name(toolName)
                .description(description)
                .inputSchema(RestInputSchemaBuilder.build(parameters, requestBody))
                .invoker(new RestToolInvoker(descriptor, config))
                .build();
    }

    private String resolveRawPath(Class<?> clazz, Method method) {
        String classPath = firstRestPath(clazz.getAnnotations());
        String methodPath = firstRestPath(method.getAnnotations());
        String combined = joinPaths(classPath, methodPath);
        return combined == null ? "" : combined;
    }

    private String resolveHttpMethod(Method method) {
        Annotation[] annotations = method.getAnnotations();
        if (findAnnotationBySimpleName(annotations, "GET", "GetMapping") != null) return "GET";
        if (findAnnotationBySimpleName(annotations, "POST", "PostMapping") != null) return "POST";
        if (findAnnotationBySimpleName(annotations, "PUT", "PutMapping") != null) return "PUT";
        if (findAnnotationBySimpleName(annotations, "PATCH", "PatchMapping") != null) return "PATCH";
        if (findAnnotationBySimpleName(annotations, "DELETE", "DeleteMapping") != null) return "DELETE";

        Annotation requestMapping = findAnnotationBySimpleName(annotations, "RequestMapping");
        String methodValue = firstStringAttribute(requestMapping, "method");
        return methodValue != null ? methodValue.toUpperCase() : "POST";
    }

    private String resolvePath(Class<?> clazz, Method method, String toolName) {
        String classPath = firstRestPath(clazz.getAnnotations());
        String methodPath = firstRestPath(method.getAnnotations());
        String combined = joinPaths(classPath, methodPath);
        if (combined == null || combined.isEmpty() || "/".equals(combined)) {
            return "/" + toolName.replace("_", "/");
        }
        return combined;
    }

    private String firstRestPath(Annotation[] annotations) {
        for (Annotation annotation : annotations) {
            String simpleName = annotation.annotationType().getSimpleName();
            if ("Path".equals(simpleName)
                    || "RequestMapping".equals(simpleName)
                    || "GetMapping".equals(simpleName)
                    || "PostMapping".equals(simpleName)
                    || "PutMapping".equals(simpleName)
                    || "PatchMapping".equals(simpleName)
                    || "DeleteMapping".equals(simpleName)) {
                String value = firstStringAttribute(annotation, "path");
                if (value == null) {
                    value = firstStringAttribute(annotation, "value");
                }
                if (value != null) {
                    return value;
                }
            }
        }
        return null;
    }

    private String joinPaths(String classPath, String methodPath) {
        String left = normalizePath(classPath);
        String right = normalizePath(methodPath);
        if (left == null) return right;
        if (right == null) return left;
        if ("/".equals(left)) return right;
        if ("/".equals(right)) return left;
        return left + right;
    }

    private String normalizePath(String path) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        String normalized = path.startsWith("/") ? path : "/" + path;
        if (normalized.length() > 1 && normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private Annotation findRestParameterAnnotation(Annotation[] annotations) {
        return findAnnotationBySimpleName(annotations,
                "PathParam", "PathVariable",
                "QueryParam", "RequestParam",
                "HeaderParam", "RequestHeader",
                "CookieParam", "CookieValue");
    }

    private String resolveParameterName(McpParam mcpParam, Annotation restParam, int index) {
        if (mcpParam != null && mcpParam.name() != null && !mcpParam.name().isEmpty()) {
            return mcpParam.name();
        }
        String restName = firstStringAttribute(restParam, "name");
        if (restName == null) {
            restName = firstStringAttribute(restParam, "value");
        }
        return restName != null ? restName : "arg" + index;
    }

    private ParameterLocation resolveParameterLocation(Annotation restParam) {
        if (restParam == null) {
            return ParameterLocation.QUERY;
        }
        String simpleName = restParam.annotationType().getSimpleName();
        if ("PathParam".equals(simpleName) || "PathVariable".equals(simpleName)) {
            return ParameterLocation.PATH;
        }
        if ("HeaderParam".equals(simpleName) || "RequestHeader".equals(simpleName)) {
            return ParameterLocation.HEADER;
        }
        if ("CookieParam".equals(simpleName) || "CookieValue".equals(simpleName)) {
            return ParameterLocation.COOKIE;
        }
        return ParameterLocation.QUERY;
    }

    private boolean resolveRequired(McpParam mcpParam, Annotation restParam) {
        ParameterLocation location = resolveParameterLocation(restParam);
        if (location == ParameterLocation.PATH) {
            return true;
        }
        if (mcpParam != null && !mcpParam.required()) {
            return false;
        }
        if (restParam == null) {
            return mcpParam != null && mcpParam.required();
        }
        boolean defaultRequired = defaultRequiredFor(restParam);
        return resolveBooleanAttribute(restParam, "required", defaultRequired);
    }

    private boolean defaultRequiredFor(Annotation restParam) {
        String simpleName = restParam.annotationType().getSimpleName();
        if ("RequestParam".equals(simpleName)
                || "PathVariable".equals(simpleName)
                || "RequestHeader".equals(simpleName)) {
            return true;
        }
        return false;
    }

    private String resolveDefaultValue(McpParam mcpParam, Annotation restParam) {
        if (mcpParam != null && mcpParam.defaultValue() != null && !mcpParam.defaultValue().isEmpty()) {
            return mcpParam.defaultValue();
        }
        return firstStringAttribute(restParam, "defaultValue");
    }

    private Annotation findAnnotationBySimpleName(Annotation[] annotations, String... simpleNames) {
        for (Annotation annotation : annotations) {
            String actualName = annotation.annotationType().getSimpleName();
            for (String simpleName : simpleNames) {
                if (simpleName.equals(actualName)) {
                    return annotation;
                }
            }
        }
        return null;
    }

    private String firstStringAttribute(Annotation annotation, String attributeName) {
        if (annotation == null) {
            return null;
        }
        try {
            Object value = annotation.annotationType().getMethod(attributeName).invoke(annotation);
            return firstStringValue(value);
        } catch (Exception e) {
            return null;
        }
    }

    private String firstStringValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String) {
            String str = (String) value;
            return str.isEmpty() ? null : str;
        }
        if (value instanceof String[]) {
            String[] values = (String[]) value;
            return values.length == 0 || values[0].isEmpty() ? null : values[0];
        }
        if (value.getClass().isArray()) {
            Object[] values = (Object[]) value;
            return values.length == 0 ? null : values[0].toString();
        }
        String str = value.toString();
        if (str.indexOf('.') >= 0) {
            str = str.substring(str.lastIndexOf('.') + 1);
        }
        return str.isEmpty() ? null : str;
    }

    private boolean resolveBooleanAttribute(Annotation annotation, String attributeName, boolean defaultValue) {
        if (annotation == null) {
            return defaultValue;
        }
        try {
            Object value = annotation.annotationType().getMethod(attributeName).invoke(annotation);
            return value instanceof Boolean ? ((Boolean) value).booleanValue() : defaultValue;
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private String javaTypeToSchemaType(Class<?> type) {
        if (type == String.class) return "string";
        if (type.isEnum()) return "string";
        if (type == int.class || type == Integer.class
                || type == long.class || type == Long.class) return "integer";
        if (type == boolean.class || type == Boolean.class) return "boolean";
        if (type == double.class || type == Double.class
                || type == float.class || type == Float.class) return "number";
        if (type.isArray() || java.util.Collection.class.isAssignableFrom(type)) return "array";
        if (java.util.Map.class.isAssignableFrom(type) || type == Object.class) return "object";
        return "object";
    }

    private JsonSchema schemaForJavaType(Class<?> type, String description, Set<Class<?>> seen) {
        if (type == String.class || type == Character.class || type == char.class) {
            return JsonSchema.string(description);
        }
        if (type.isEnum()) {
            Object[] constants = type.getEnumConstants();
            List<String> values = new ArrayList<String>(constants.length);
            for (Object constant : constants) {
                values.add(((Enum<?>) constant).name());
            }
            return JsonSchema.enumOf(values, description);
        }
        if (type == int.class || type == Integer.class
                || type == long.class || type == Long.class
                || type == short.class || type == Short.class
                || type == byte.class || type == Byte.class) {
            return JsonSchema.integer(description);
        }
        if (type == boolean.class || type == Boolean.class) {
            return JsonSchema.bool(description);
        }
        if (type == double.class || type == Double.class
                || type == float.class || type == Float.class) {
            return JsonSchema.number(description);
        }
        if (type.isArray()) {
            return JsonSchema.array(schemaForJavaType(type.getComponentType(), null, seen), description);
        }
        if (java.util.Collection.class.isAssignableFrom(type)) {
            return JsonSchema.array(JsonSchema.string(null), description);
        }
        if (type == Object.class || java.util.Map.class.isAssignableFrom(type)) {
            return JsonSchema.object().description(description).build();
        }
        if (seen.contains(type)) {
            return JsonSchema.object().description(description).build();
        }

        seen.add(type);
        JsonSchema.ObjectBuilder builder = JsonSchema.object().description(description);
        for (Field field : type.getDeclaredFields()) {
            int modifiers = field.getModifiers();
            if (field.isSynthetic()
                    || Modifier.isStatic(modifiers)
                    || Modifier.isTransient(modifiers)) {
                continue;
            }
            builder.property(field.getName(), schemaForJavaType(field.getType(), null, seen));
        }
        seen.remove(type);
        return builder.build();
    }

}
