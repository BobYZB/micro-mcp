package io.micromcp.protocol;

import io.micromcp.core.ListChangedListener;
import io.micromcp.core.McpRegistry;
import io.micromcp.core.ProtocolVersion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Legacy MCP protocol handler implementing the stateful handshake model
 * (2025-11-25 and earlier). Backward-compatible public API is preserved:
 * single-argument {@link #handleRequest(JsonRpcRequest)} and
 * {@link #handleBatch(List)} delegate to the default session.
 */
public class McpProtocolHandler extends AbstractProtocolHandler {

    /** Latest legacy MCP protocol version supported by this server. */
    public static final String LATEST_PROTOCOL_VERSION = "2025-11-25";

    private static final String DEFAULT_SESSION = "default";

    private final ConcurrentHashMap<String, SessionState> sessionStates =
            new ConcurrentHashMap<String, SessionState>();
    private final ConcurrentLinkedQueue<JsonRpcRequest> pendingNotifications =
            new ConcurrentLinkedQueue<JsonRpcRequest>();

    public McpProtocolHandler(McpRegistry registry) {
        this(registry, "micro-mcp", "1.0.0");
    }

    public McpProtocolHandler(McpRegistry registry, String serverName, String serverVersion) {
        super(registry, serverName, serverVersion);
        this.registry.addListChangedListener(new ListChangedListener() {
            @Override
            public void onListChanged(String listName) {
                enqueueListChangedNotification(listName);
            }
        });
        handlers.put("initialize", new InitializeHandler());
        handlers.put("notifications/initialized", new InitializedNotificationHandler());
    }

    /**
     * Handle a JSON-RPC request using the default session.
     */
    public JsonRpcResponse handleRequest(JsonRpcRequest request) {
        return handleRequest(DEFAULT_SESSION, request);
    }

    /**
     * Handle a batch of JSON-RPC requests using the default session.
     */
    public List<JsonRpcResponse> handleBatch(List<JsonRpcRequest> requests) {
        return handleBatch(DEFAULT_SESSION, requests);
    }

    @Override
    public void endSession(String sessionId) {
        sessionStates.remove(sessionId);
    }

    @Override
    public List<JsonRpcRequest> drainPendingNotifications() {
        List<JsonRpcRequest> notifications = new ArrayList<JsonRpcRequest>();
        JsonRpcRequest notification;
        while ((notification = pendingNotifications.poll()) != null) {
            notifications.add(notification);
        }
        return notifications;
    }

    @Override
    protected boolean isAllowedBeforeReady(String sessionId, String method) {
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

    private void enqueueListChangedNotification(String listName) {
        JsonRpcRequest notification = new JsonRpcRequest();
        notification.setMethod("notifications/" + listName + "/list_changed");
        notification.setParams(Collections.<String, Object>emptyMap());
        pendingNotifications.add(notification);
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

        private String negotiateProtocolVersion(Map<String, Object> params) throws JsonRpcException {
            if (params != null && params.get("protocolVersion") != null) {
                String requested = String.valueOf(params.get("protocolVersion"));
                ProtocolVersion version = ProtocolVersion.parse(requested);
                if (version != null && version.isSupported()) {
                    return version.getValue();
                }
                throw new JsonRpcException(new JsonRpcError(
                        JsonRpcError.VERSION_NOT_SUPPORTED,
                        "Protocol version not supported: " + requested));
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
}
