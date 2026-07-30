package io.micromcp.protocol;

import io.micromcp.core.ContentItem;
import io.micromcp.core.InvocationContext;
import io.micromcp.core.JsonSchema;
import io.micromcp.core.ListChangedListener;
import io.micromcp.core.McpRegistry;
import io.micromcp.core.PromptArgument;
import io.micromcp.core.PromptDefinition;
import io.micromcp.core.PromptMessage;
import io.micromcp.core.PromptResult;
import io.micromcp.core.ResourceContent;
import io.micromcp.core.ResourceDefinition;
import io.micromcp.core.ResourceReadException;
import io.micromcp.core.ResourceTemplateDefinition;
import io.micromcp.core.ToolDefinition;
import io.micromcp.core.ToolInvocationException;
import io.micromcp.core.ToolResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Core JSON-RPC router that dispatches requests to registered {@link MethodHandler} instances.
 * Pre-registers 8 built-in MCP handlers on construction.
 */
public class McpProtocolHandler {

    private static final Logger log = LoggerFactory.getLogger(McpProtocolHandler.class);

    /** Latest MCP protocol version supported by this server. */
    public static final String LATEST_PROTOCOL_VERSION = "2025-11-25";

    private final McpRegistry registry;
    private final Map<String, MethodHandler> handlers = new ConcurrentHashMap<String, MethodHandler>();
    private final Set<String> resourceSubscriptions =
            Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());
    private final ConcurrentLinkedQueue<JsonRpcRequest> pendingNotifications =
            new ConcurrentLinkedQueue<JsonRpcRequest>();
    private static final int DEFAULT_PAGE_LIMIT = 100;
    private final String serverName;
    private final String serverVersion;
    private static final String DEFAULT_SESSION = "default";
    private final ConcurrentHashMap<String, SessionState> sessionStates =
            new ConcurrentHashMap<String, SessionState>();

    public McpProtocolHandler(McpRegistry registry) {
        this(registry, "micro-mcp", "1.0.0");
    }

    public McpProtocolHandler(McpRegistry registry, String serverName, String serverVersion) {
        this.registry = registry;
        this.serverName = serverName;
        this.serverVersion = serverVersion;
        this.registry.addListChangedListener(new ListChangedListener() {
            @Override
            public void onListChanged(String listName) {
                enqueueListChangedNotification(listName);
            }
        });
        registerBuiltInHandlers();
    }

    /**
     * Register (or override) a handler for the given JSON-RPC method name.
     */
    public void registerHandler(String method, MethodHandler handler) {
        handlers.put(method, handler);
    }

    public List<JsonRpcRequest> drainPendingNotifications() {
        List<JsonRpcRequest> notifications = new ArrayList<JsonRpcRequest>();
        JsonRpcRequest notification;
        while ((notification = pendingNotifications.poll()) != null) {
            notifications.add(notification);
        }
        return notifications;
    }

    private void enqueueListChangedNotification(String listName) {
        JsonRpcRequest notification = new JsonRpcRequest();
        notification.setMethod("notifications/" + listName + "/list_changed");
        notification.setParams(Collections.<String, Object>emptyMap());
        pendingNotifications.add(notification);
    }

    /**
     * Handle a JSON-RPC request: route to the matching handler and return a response.
     * Never throws — all errors are captured as JSON-RPC error responses.
     *
     * <p>Uses the {@value #DEFAULT_SESSION} default session for backward compatibility
     * with callers that are not session-aware.
     */
    public JsonRpcResponse handleRequest(JsonRpcRequest request) {
        return handleRequest(DEFAULT_SESSION, request);
    }

    /**
     * Handle a JSON-RPC request for a specific session.
     */
    public JsonRpcResponse handleRequest(String sessionId, JsonRpcRequest request) {
        if (request == null) {
            JsonRpcResponse response = new JsonRpcResponse();
            response.setError(new JsonRpcError(JsonRpcError.INVALID_REQUEST, "Request is null"));
            return response;
        }

        boolean notification = request.getId() == null;
        JsonRpcResponse response = new JsonRpcResponse();
        response.setId(request.getId());

        if (!isAllowedBeforeReady(sessionId, request.getMethod())) {
            if (notification) {
                return null;
            }
            response.setError(new JsonRpcError(
                    JsonRpcError.INVALID_REQUEST,
                    "Server not initialized; call initialize and notifications/initialized first"));
            return response;
        }

        MethodHandler handler = handlers.get(request.getMethod());
        if (handler == null) {
            if (notification) {
                return null;
            }
            response.setError(new JsonRpcError(
                    JsonRpcError.METHOD_NOT_FOUND,
                    "Method not found: " + request.getMethod()));
            return response;
        }

        try {
            Object result = handler.handle(sessionId, request.getParams());
            if (notification) {
                return null;
            }
            response.setResult(result);
        } catch (JsonRpcException e) {
            if (notification) {
                return null;
            }
            response.setError(e.getError());
        } catch (Exception e) {
            if (notification) {
                return null;
            }
            log.error("Unexpected error handling method {}", request.getMethod(), e);
            response.setError(new JsonRpcError(JsonRpcError.INTERNAL_ERROR, "Internal error: " + e.getMessage()));
        }

        return response;
    }

    public List<JsonRpcResponse> handleBatch(List<JsonRpcRequest> requests) {
        return handleBatch(DEFAULT_SESSION, requests);
    }

    public List<JsonRpcResponse> handleBatch(String sessionId, List<JsonRpcRequest> requests) {
        List<JsonRpcResponse> responses = new ArrayList<JsonRpcResponse>();
        for (JsonRpcRequest request : requests) {
            JsonRpcResponse response = handleRequest(sessionId, request);
            if (response != null) {
                responses.add(response);
            }
        }
        return responses;
    }

    /**
     * Discard all state for the given session. Called when the transport detects
     * that the session has ended.
     */
    public void endSession(String sessionId) {
        sessionStates.remove(sessionId);
    }

    // -------------------------------------------------------------------------
    // Built-in handler registration
    // -------------------------------------------------------------------------

    private void registerBuiltInHandlers() {
        handlers.put("ping", new PingHandler());
        handlers.put("initialize", new InitializeHandler());
        handlers.put("notifications/initialized", new InitializedNotificationHandler());
        handlers.put("tools/list", new ToolsListHandler());
        handlers.put("tools/call", new ToolsCallHandler());
        handlers.put("resources/list", new ResourcesListHandler());
        handlers.put("resources/templates/list", new ResourceTemplatesListHandler());
        handlers.put("resources/read", new ResourcesReadHandler());
        handlers.put("resources/subscribe", new ResourcesSubscribeHandler());
        handlers.put("resources/unsubscribe", new ResourcesUnsubscribeHandler());
        handlers.put("prompts/list", new PromptsListHandler());
        handlers.put("prompts/get", new PromptsGetHandler());
    }

    private boolean isAllowedBeforeReady(String sessionId, String method) {
        SessionState state = sessionState(sessionId);
        if (state.lifecycleState == LifecycleState.READY) {
            return true;
        }
        return "initialize".equals(method)
                || "notifications/initialized".equals(method)
                || "ping".equals(method);
    }

    private SessionState sessionState(String sessionId) {
        SessionState state = sessionStates.get(sessionId);
        if (state == null) {
            SessionState fresh = new SessionState();
            SessionState existing = sessionStates.putIfAbsent(sessionId, fresh);
            state = existing != null ? existing : fresh;
        }
        return state;
    }

    private static final class SessionState {
        private volatile LifecycleState lifecycleState = LifecycleState.NEW;
        private volatile String negotiatedProtocolVersion = LATEST_PROTOCOL_VERSION;
    }

    private enum LifecycleState {
        NEW,
        INITIALIZED,
        READY
    }

    private <T> Page<T> paginate(List<T> values, Map<String, Object> params) throws JsonRpcException {
        int cursor = integerParam(params, "cursor", 0);
        int limit = integerParam(params, "limit", DEFAULT_PAGE_LIMIT);
        if (cursor < 0) {
            throw new JsonRpcException(new JsonRpcError(
                    JsonRpcError.INVALID_PARAMS, "cursor must be greater than or equal to 0"));
        }
        if (limit <= 0) {
            throw new JsonRpcException(new JsonRpcError(
                    JsonRpcError.INVALID_PARAMS, "limit must be greater than 0"));
        }

        int from = Math.min(cursor, values.size());
        int to = Math.min(from + limit, values.size());
        List<T> pageItems = new ArrayList<T>(values.subList(from, to));
        String nextCursor = to < values.size() ? String.valueOf(to) : null;
        return new Page<T>(pageItems, nextCursor);
    }

    private int integerParam(Map<String, Object> params, String name, int defaultValue) throws JsonRpcException {
        if (params == null || !params.containsKey(name) || params.get(name) == null) {
            return defaultValue;
        }
        Object value = params.get(name);
        try {
            if (value instanceof Number) {
                return ((Number) value).intValue();
            }
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException e) {
            throw new JsonRpcException(new JsonRpcError(
                    JsonRpcError.INVALID_PARAMS, name + " must be an integer"));
        }
    }

    private static final class Page<T> {
        private final List<T> items;
        private final String nextCursor;

        private Page(List<T> items, String nextCursor) {
            this.items = items;
            this.nextCursor = nextCursor;
        }
    }

    // -------------------------------------------------------------------------
    // ping
    // -------------------------------------------------------------------------

    private static final class PingHandler implements MethodHandler {
        @Override
        public Object handle(Map<String, Object> params) throws JsonRpcException {
            return Collections.emptyMap();
        }
    }

    // -------------------------------------------------------------------------
    // initialize
    // -------------------------------------------------------------------------

    private final class InitializeHandler implements MethodHandler {
        @Override
        public Object handle(Map<String, Object> params) throws JsonRpcException {
            return handle(DEFAULT_SESSION, params);
        }

        @Override
        public Object handle(String sessionId, Map<String, Object> params) throws JsonRpcException {
            SessionState state = sessionState(sessionId);
            state.negotiatedProtocolVersion = negotiateProtocolVersion(params);
            state.lifecycleState = LifecycleState.INITIALIZED;

            Map<String, Object> result = new LinkedHashMap<String, Object>();
            result.put("protocolVersion", state.negotiatedProtocolVersion);

            Map<String, Object> capabilities = new LinkedHashMap<String, Object>();
            capabilities.put("tools", Collections.singletonMap("listChanged", true));
            Map<String, Object> resourcesCapability = new LinkedHashMap<String, Object>();
            resourcesCapability.put("listChanged", true);
            resourcesCapability.put("subscribe", true);
            capabilities.put("resources", resourcesCapability);
            capabilities.put("prompts", Collections.singletonMap("listChanged", true));
            result.put("capabilities", capabilities);

            Map<String, Object> serverInfo = new LinkedHashMap<String, Object>();
            serverInfo.put("name", serverName);
            serverInfo.put("version", serverVersion);
            result.put("serverInfo", serverInfo);

            return result;
        }

        private String negotiateProtocolVersion(Map<String, Object> params) {
            if (params != null && params.get("protocolVersion") != null) {
                String requested = String.valueOf(params.get("protocolVersion"));
                if ("2025-11-25".equals(requested)
                        || "2025-06-18".equals(requested)
                        || "2024-11-05".equals(requested)) {
                    return requested;
                }
            }
            return LATEST_PROTOCOL_VERSION;
        }
    }

    private final class InitializedNotificationHandler implements MethodHandler {
        @Override
        public Object handle(Map<String, Object> params) throws JsonRpcException {
            return handle(DEFAULT_SESSION, params);
        }

        @Override
        public Object handle(String sessionId, Map<String, Object> params) throws JsonRpcException {
            SessionState state = sessionState(sessionId);
            if (state.lifecycleState == LifecycleState.NEW) {
                throw new JsonRpcException(new JsonRpcError(
                        JsonRpcError.INVALID_REQUEST,
                        "Received initialized notification before initialize"));
            }
            state.lifecycleState = LifecycleState.READY;
            return Collections.emptyMap();
        }
    }

    // -------------------------------------------------------------------------
    // tools/list
    // -------------------------------------------------------------------------

    private final class ToolsListHandler implements MethodHandler {
        @Override
        public Object handle(Map<String, Object> params) throws JsonRpcException {
            List<ToolDefinition> toolDefs = new ArrayList<ToolDefinition>(registry.listTools());
            Collections.sort(toolDefs, new Comparator<ToolDefinition>() {
                @Override
                public int compare(ToolDefinition left, ToolDefinition right) {
                    return left.getName().compareTo(right.getName());
                }
            });
            Page<ToolDefinition> page = paginate(toolDefs, params);
            List<Map<String, Object>> tools = new ArrayList<Map<String, Object>>(page.items.size());

            for (ToolDefinition def : page.items) {
                Map<String, Object> entry = new LinkedHashMap<String, Object>();
                entry.put("name", def.getName());
                entry.put("description", def.getDescription());
                entry.put("inputSchema", serializeInputSchema(def));
                tools.add(entry);
            }

            Map<String, Object> result = new HashMap<String, Object>();
            result.put("tools", tools);
            if (page.nextCursor != null) {
                result.put("nextCursor", page.nextCursor);
            }
            return result;
        }

        private Map<String, Object> serializeInputSchema(ToolDefinition def) {
            if (def.getInputSchema() == null) {
                Map<String, Object> schema = new LinkedHashMap<String, Object>();
                schema.put("type", "object");
                schema.put("properties", Collections.emptyMap());
                return schema;
            }
            return serializeJsonSchema(def.getInputSchema());
        }

        private Map<String, Object> serializeJsonSchema(JsonSchema inputSchema) {
            Map<String, Object> schema = new LinkedHashMap<String, Object>();
            schema.put("type", inputSchema.getType());
            if (inputSchema.getDescription() != null) {
                schema.put("description", inputSchema.getDescription());
            }
            if (!inputSchema.getProperties().isEmpty()) {
                Map<String, Object> properties = new LinkedHashMap<String, Object>();
                for (Map.Entry<String, JsonSchema> property : inputSchema.getProperties().entrySet()) {
                    properties.put(property.getKey(), serializeJsonSchema(property.getValue()));
                }
                schema.put("properties", properties);
            }
            if (!inputSchema.getRequired().isEmpty()) {
                schema.put("required", inputSchema.getRequired());
            }
            if (inputSchema.getEnumValues() != null && !inputSchema.getEnumValues().isEmpty()) {
                schema.put("enum", inputSchema.getEnumValues());
            }
            if (inputSchema.getItems() != null) {
                schema.put("items", serializeJsonSchema(inputSchema.getItems()));
            }
            if (inputSchema.getDefaultValue() != null) {
                schema.put("default", inputSchema.getDefaultValue());
            }
            return schema;
        }
    }

    // -------------------------------------------------------------------------
    // tools/call
    // -------------------------------------------------------------------------

    private final class ToolsCallHandler implements MethodHandler {
        @Override
        public Object handle(Map<String, Object> params) throws JsonRpcException {
            if (params == null || !params.containsKey("name")) {
                throw new JsonRpcException(new JsonRpcError(
                        JsonRpcError.INVALID_PARAMS, "Missing required param: name"));
            }

            String toolName = (String) params.get("name");
            ToolDefinition tool = registry.getTool(toolName);
            if (tool == null) {
                throw new JsonRpcException(new JsonRpcError(
                        JsonRpcError.INVALID_PARAMS, "Tool not found: " + toolName));
            }

            Object rawArguments = params.get("arguments");
            if (rawArguments != null && !(rawArguments instanceof Map)) {
                throw new JsonRpcException(new JsonRpcError(
                        JsonRpcError.INVALID_PARAMS, "arguments must be an object"));
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> arguments = rawArguments != null
                    ? new LinkedHashMap<String, Object>((Map<String, Object>) rawArguments)
                    : new LinkedHashMap<String, Object>();

            arguments = validateAndApplyDefaults(tool, arguments);

            // Extract progress token from _meta if present
            InvocationContext ctx = buildInvocationContext(params);

            ToolResult toolResult;
            try {
                toolResult = tool.getInvoker().invoke(arguments, ctx);
            } catch (ToolInvocationException e) {
                toolResult = ToolResult.error(e.getMessage());
            }

            return serializeToolResult(toolResult);
        }

        private Map<String, Object> validateAndApplyDefaults(ToolDefinition tool, Map<String, Object> arguments)
                throws JsonRpcException {
            JsonSchema inputSchema = tool.getInputSchema();
            if (inputSchema == null) {
                return arguments;
            }
            return validateObject(inputSchema, arguments, "arguments");
        }

        private Map<String, Object> validateObject(JsonSchema schema, Map<String, Object> value, String path)
                throws JsonRpcException {
            Map<String, Object> normalized = new LinkedHashMap<String, Object>(value);

            for (Map.Entry<String, JsonSchema> property : schema.getProperties().entrySet()) {
                String name = property.getKey();
                JsonSchema propertySchema = property.getValue();
                if (!normalized.containsKey(name) && propertySchema.getDefaultValue() != null) {
                    normalized.put(name, propertySchema.getDefaultValue());
                }
            }

            for (String requiredName : schema.getRequired()) {
                if (!normalized.containsKey(requiredName) || normalized.get(requiredName) == null) {
                    throw invalidParams("Missing required argument: " + trimArgumentPath(path + "." + requiredName));
                }
            }

            for (Map.Entry<String, JsonSchema> property : schema.getProperties().entrySet()) {
                String name = property.getKey();
                if (!normalized.containsKey(name) || normalized.get(name) == null) {
                    continue;
                }
                Object normalizedValue = validateValue(property.getValue(), normalized.get(name), path + "." + name);
                normalized.put(name, normalizedValue);
            }

            return normalized;
        }

        private Object validateValue(JsonSchema schema, Object value, String path) throws JsonRpcException {
            String type = schema.getType();
            if ("object".equals(type)) {
                if (!(value instanceof Map)) {
                    throw invalidParams("Argument " + trimArgumentPath(path) + " must be an object");
                }
                @SuppressWarnings("unchecked")
                Map<String, Object> objectValue = (Map<String, Object>) value;
                return validateObject(schema, objectValue, path);
            }
            if ("array".equals(type)) {
                if (!(value instanceof List)) {
                    throw invalidParams("Argument " + trimArgumentPath(path) + " must be an array");
                }
                if (schema.getItems() != null) {
                    List<?> listValue = (List<?>) value;
                    for (int i = 0; i < listValue.size(); i++) {
                        validateValue(schema.getItems(), listValue.get(i), path + "[" + i + "]");
                    }
                }
                return value;
            }
            if ("boolean".equals(type) && !(value instanceof Boolean)) {
                throw invalidParams("Argument " + trimArgumentPath(path) + " must be a boolean");
            }
            if ("integer".equals(type) && !isInteger(value)) {
                throw invalidParams("Argument " + trimArgumentPath(path) + " must be an integer");
            }
            if ("number".equals(type) && !(value instanceof Number)) {
                throw invalidParams("Argument " + trimArgumentPath(path) + " must be a number");
            }
            if ("string".equals(type) && !(value instanceof String)) {
                throw invalidParams("Argument " + trimArgumentPath(path) + " must be a string");
            }
            if (schema.getEnumValues() != null
                    && !schema.getEnumValues().isEmpty()
                    && !schema.getEnumValues().contains(String.valueOf(value))) {
                throw invalidParams("Argument " + trimArgumentPath(path)
                        + " must be one of: " + schema.getEnumValues());
            }
            return value;
        }

        private boolean isInteger(Object value) {
            if (value instanceof Byte || value instanceof Short
                    || value instanceof Integer || value instanceof Long) {
                return true;
            }
            if (value instanceof Number) {
                double doubleValue = ((Number) value).doubleValue();
                return Math.rint(doubleValue) == doubleValue;
            }
            return false;
        }

        private JsonRpcException invalidParams(String message) {
            return new JsonRpcException(new JsonRpcError(JsonRpcError.INVALID_PARAMS, message));
        }

        private String trimArgumentPath(String path) {
            return path.startsWith("arguments.") ? path.substring("arguments.".length()) : path;
        }

        private InvocationContext buildInvocationContext(Map<String, Object> params) {
            if (params.containsKey("_meta")) {
                @SuppressWarnings("unchecked")
                Map<String, Object> meta = (Map<String, Object>) params.get("_meta");
                if (meta != null && meta.containsKey("progressToken")) {
                    String token = String.valueOf(meta.get("progressToken"));
                    // No transport reference here — progress notifications are wired by the server layer.
                    // Return a context with the token but a no-op reporter; the server can replace it.
                    return InvocationContext.withProgress(token, (progress, total) -> { });
                }
            }
            return InvocationContext.empty();
        }

        private Map<String, Object> serializeToolResult(ToolResult result) {
            List<Map<String, Object>> contentList = new ArrayList<Map<String, Object>>();
            for (ContentItem item : result.getContent()) {
                Map<String, Object> c = new LinkedHashMap<String, Object>();
                c.put("type", item.getType());
                if (item.getText() != null) {
                    c.put("text", item.getText());
                }
                if (item.getMimeType() != null) {
                    c.put("mimeType", item.getMimeType());
                }
                if (item.getData() != null) {
                    c.put("data", item.getData());
                }
                if (item.getUri() != null) {
                    c.put("uri", item.getUri());
                }
                contentList.add(c);
            }

            Map<String, Object> response = new LinkedHashMap<String, Object>();
            response.put("content", contentList);
            if (result.getStructuredContent() != null) {
                response.put("structuredContent", result.getStructuredContent());
            }
            response.put("isError", result.isError());
            return response;
        }
    }

    // -------------------------------------------------------------------------
    // resources/list
    // -------------------------------------------------------------------------

    private final class ResourcesListHandler implements MethodHandler {
        @Override
        public Object handle(Map<String, Object> params) throws JsonRpcException {
            List<ResourceDefinition> defs = new ArrayList<ResourceDefinition>(registry.listResources());
            Collections.sort(defs, new Comparator<ResourceDefinition>() {
                @Override
                public int compare(ResourceDefinition left, ResourceDefinition right) {
                    return left.getUri().compareTo(right.getUri());
                }
            });
            Page<ResourceDefinition> page = paginate(defs, params);
            List<Map<String, Object>> resources = new ArrayList<Map<String, Object>>(page.items.size());

            for (ResourceDefinition def : page.items) {
                Map<String, Object> entry = new LinkedHashMap<String, Object>();
                entry.put("uri", def.getUri());
                entry.put("name", def.getName());
                if (def.getDescription() != null) {
                    entry.put("description", def.getDescription());
                }
                if (def.getMimeType() != null) {
                    entry.put("mimeType", def.getMimeType());
                }
                resources.add(entry);
            }

            Map<String, Object> result = new HashMap<String, Object>();
            result.put("resources", resources);
            if (page.nextCursor != null) {
                result.put("nextCursor", page.nextCursor);
            }
            return result;
        }
    }

    // -------------------------------------------------------------------------
    // resources/templates/list
    // -------------------------------------------------------------------------

    private final class ResourceTemplatesListHandler implements MethodHandler {
        @Override
        public Object handle(Map<String, Object> params) throws JsonRpcException {
            List<ResourceTemplateDefinition> defs =
                    new ArrayList<ResourceTemplateDefinition>(registry.listResourceTemplates());
            Collections.sort(defs, new Comparator<ResourceTemplateDefinition>() {
                @Override
                public int compare(ResourceTemplateDefinition left, ResourceTemplateDefinition right) {
                    return left.getUriTemplate().compareTo(right.getUriTemplate());
                }
            });
            Page<ResourceTemplateDefinition> page = paginate(defs, params);
            List<Map<String, Object>> templates = new ArrayList<Map<String, Object>>(page.items.size());

            for (ResourceTemplateDefinition def : page.items) {
                Map<String, Object> entry = new LinkedHashMap<String, Object>();
                entry.put("uriTemplate", def.getUriTemplate());
                entry.put("name", def.getName());
                if (def.getDescription() != null) {
                    entry.put("description", def.getDescription());
                }
                if (def.getMimeType() != null) {
                    entry.put("mimeType", def.getMimeType());
                }
                templates.add(entry);
            }

            Map<String, Object> result = new HashMap<String, Object>();
            result.put("resourceTemplates", templates);
            if (page.nextCursor != null) {
                result.put("nextCursor", page.nextCursor);
            }
            return result;
        }
    }

    // -------------------------------------------------------------------------
    // resources/read
    // -------------------------------------------------------------------------

    private final class ResourcesReadHandler implements MethodHandler {
        @Override
        public Object handle(Map<String, Object> params) throws JsonRpcException {
            if (params == null || !params.containsKey("uri")) {
                throw new JsonRpcException(new JsonRpcError(
                        JsonRpcError.INVALID_PARAMS, "Missing required param: uri"));
            }

            String uri = (String) params.get("uri");
            ResourceDefinition resource = registry.getResource(uri);
            if (resource == null) {
                throw new JsonRpcException(new JsonRpcError(
                        JsonRpcError.INVALID_PARAMS, "Resource not found: " + uri));
            }

            ResourceContent content;
            try {
                content = resource.getReader().read(uri);
            } catch (ResourceReadException e) {
                throw new JsonRpcException(new JsonRpcError(
                        JsonRpcError.INTERNAL_ERROR, "Failed to read resource: " + e.getMessage()));
            }

            Map<String, Object> contentEntry = new LinkedHashMap<String, Object>();
            contentEntry.put("uri", content.getUri());
            if (content.getMimeType() != null) {
                contentEntry.put("mimeType", content.getMimeType());
            }
            if (content.getText() != null) {
                contentEntry.put("text", content.getText());
            }
            if (content.getBlob() != null) {
                contentEntry.put("blob", content.getBlob());
            }

            Map<String, Object> result = new HashMap<String, Object>();
            result.put("contents", Collections.singletonList(contentEntry));
            return result;
        }
    }

    // -------------------------------------------------------------------------
    // resources/subscribe
    // -------------------------------------------------------------------------

    private final class ResourcesSubscribeHandler implements MethodHandler {
        @Override
        public Object handle(Map<String, Object> params) throws JsonRpcException {
            String uri = requiredStringParam(params, "uri");
            if (!isKnownResourceUri(uri)) {
                throw new JsonRpcException(new JsonRpcError(
                        JsonRpcError.INVALID_PARAMS, "Resource not found: " + uri));
            }
            resourceSubscriptions.add(uri);
            return Collections.emptyMap();
        }
    }

    // -------------------------------------------------------------------------
    // resources/unsubscribe
    // -------------------------------------------------------------------------

    private final class ResourcesUnsubscribeHandler implements MethodHandler {
        @Override
        public Object handle(Map<String, Object> params) throws JsonRpcException {
            String uri = requiredStringParam(params, "uri");
            resourceSubscriptions.remove(uri);
            return Collections.emptyMap();
        }
    }

    private String requiredStringParam(Map<String, Object> params, String name) throws JsonRpcException {
        if (params == null || !params.containsKey(name)) {
            throw new JsonRpcException(new JsonRpcError(
                    JsonRpcError.INVALID_PARAMS, "Missing required param: " + name));
        }
        return String.valueOf(params.get(name));
    }

    private boolean isKnownResourceUri(String uri) {
        if (registry.getResource(uri) != null) {
            return true;
        }
        for (ResourceTemplateDefinition template : registry.listResourceTemplates()) {
            if (matchesUriTemplate(template.getUriTemplate(), uri)) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesUriTemplate(String uriTemplate, String uri) {
        StringBuilder regex = new StringBuilder();
        regex.append("^");
        boolean inVariable = false;
        for (int i = 0; i < uriTemplate.length(); i++) {
            char ch = uriTemplate.charAt(i);
            if (ch == '{') {
                inVariable = true;
                regex.append(".+");
            } else if (ch == '}') {
                inVariable = false;
            } else if (!inVariable) {
                if ("\\.[]{}()+-^$?|*".indexOf(ch) >= 0) {
                    regex.append("\\");
                }
                regex.append(ch);
            }
        }
        regex.append("$");
        return uri.matches(regex.toString());
    }

    // -------------------------------------------------------------------------
    // prompts/list
    // -------------------------------------------------------------------------

    private final class PromptsListHandler implements MethodHandler {
        @Override
        public Object handle(Map<String, Object> params) throws JsonRpcException {
            List<PromptDefinition> defs = new ArrayList<PromptDefinition>(registry.listPrompts());
            Collections.sort(defs, new Comparator<PromptDefinition>() {
                @Override
                public int compare(PromptDefinition left, PromptDefinition right) {
                    return left.getName().compareTo(right.getName());
                }
            });
            Page<PromptDefinition> page = paginate(defs, params);
            List<Map<String, Object>> prompts = new ArrayList<Map<String, Object>>(page.items.size());

            for (PromptDefinition def : page.items) {
                Map<String, Object> entry = new LinkedHashMap<String, Object>();
                entry.put("name", def.getName());
                if (def.getDescription() != null) {
                    entry.put("description", def.getDescription());
                }
                if (!def.getArguments().isEmpty()) {
                    List<Map<String, Object>> arguments = new ArrayList<Map<String, Object>>();
                    for (PromptArgument argument : def.getArguments()) {
                        Map<String, Object> argEntry = new LinkedHashMap<String, Object>();
                        argEntry.put("name", argument.getName());
                        if (argument.getDescription() != null) {
                            argEntry.put("description", argument.getDescription());
                        }
                        argEntry.put("required", argument.isRequired());
                        arguments.add(argEntry);
                    }
                    entry.put("arguments", arguments);
                }
                prompts.add(entry);
            }

            Map<String, Object> result = new HashMap<String, Object>();
            result.put("prompts", prompts);
            if (page.nextCursor != null) {
                result.put("nextCursor", page.nextCursor);
            }
            return result;
        }
    }

    // -------------------------------------------------------------------------
    // prompts/get
    // -------------------------------------------------------------------------

    private final class PromptsGetHandler implements MethodHandler {
        @Override
        public Object handle(Map<String, Object> params) throws JsonRpcException {
            if (params == null || !params.containsKey("name")) {
                throw new JsonRpcException(new JsonRpcError(
                        JsonRpcError.INVALID_PARAMS, "Missing required param: name"));
            }

            String name = (String) params.get("name");
            PromptDefinition prompt = registry.getPrompt(name);
            if (prompt == null) {
                throw new JsonRpcException(new JsonRpcError(
                        JsonRpcError.INVALID_PARAMS, "Prompt not found: " + name));
            }

            Map<String, String> arguments = validatePromptArguments(prompt, params.get("arguments"));

            PromptResult promptResult;
            try {
                promptResult = prompt.getRenderer().render(arguments);
            } catch (RuntimeException e) {
                throw new JsonRpcException(new JsonRpcError(
                        JsonRpcError.INVALID_PARAMS, "Failed to render prompt: " + e.getMessage()));
            }

            List<Map<String, Object>> messages = new ArrayList<Map<String, Object>>();
            for (PromptMessage msg : promptResult.getMessages()) {
                Map<String, Object> msgEntry = new LinkedHashMap<String, Object>();
                msgEntry.put("role", msg.getRole());
                Map<String, Object> contentEntry = new LinkedHashMap<String, Object>();
                ContentItem item = msg.getContent();
                contentEntry.put("type", item.getType());
                if (item.getText() != null) {
                    contentEntry.put("text", item.getText());
                }
                if (item.getMimeType() != null) {
                    contentEntry.put("mimeType", item.getMimeType());
                }
                if (item.getData() != null) {
                    contentEntry.put("data", item.getData());
                }
                if (item.getUri() != null) {
                    contentEntry.put("uri", item.getUri());
                }
                msgEntry.put("content", contentEntry);
                messages.add(msgEntry);
            }

            Map<String, Object> result = new LinkedHashMap<String, Object>();
            if (promptResult.getDescription() != null) {
                result.put("description", promptResult.getDescription());
            }
            result.put("messages", messages);
            return result;
        }

        private Map<String, String> validatePromptArguments(PromptDefinition prompt, Object rawArguments)
                throws JsonRpcException {
            if (rawArguments != null && !(rawArguments instanceof Map)) {
                throw new JsonRpcException(new JsonRpcError(
                        JsonRpcError.INVALID_PARAMS, "arguments must be an object"));
            }

            Map<String, String> arguments = new LinkedHashMap<String, String>();
            if (rawArguments != null) {
                @SuppressWarnings("unchecked")
                Map<String, Object> rawMap = (Map<String, Object>) rawArguments;
                for (Map.Entry<String, Object> entry : rawMap.entrySet()) {
                    if (entry.getValue() != null) {
                        arguments.put(entry.getKey(), String.valueOf(entry.getValue()));
                    }
                }
            }

            for (PromptArgument argument : prompt.getArguments()) {
                if (argument.isRequired()
                        && (!arguments.containsKey(argument.getName())
                        || arguments.get(argument.getName()) == null)) {
                    throw new JsonRpcException(new JsonRpcError(
                            JsonRpcError.INVALID_PARAMS,
                            "Missing required prompt argument: " + argument.getName()));
                }
            }

            return arguments;
        }
    }
}
