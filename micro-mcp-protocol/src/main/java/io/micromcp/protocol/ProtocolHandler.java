package io.micromcp.protocol;

import io.micromcp.core.ProtocolEra;

import java.util.List;

/**
 * Abstraction over a protocol-era-specific JSON-RPC handler.
 *
 * <p>Implementations handle either the legacy (stateful) or modern (stateless)
 * MCP protocol model. The era-aware overloads default to delegating to the
 * base two-argument methods so simple implementations do not need to care about
 * era routing.
 */
public interface ProtocolHandler {

    /**
     * Handle a single JSON-RPC request.
     */
    JsonRpcResponse handleRequest(String sessionId, JsonRpcRequest request);

    /**
     * Handle a single JSON-RPC request with an explicit protocol era.
     *
     * <p>The default implementation ignores era and delegates to
     * {@link #handleRequest(String, JsonRpcRequest)}. Routers should override
     * this to dispatch between legacy and modern handlers.
     */
    default JsonRpcResponse handleRequest(String sessionId, ProtocolEra era, JsonRpcRequest request) {
        return handleRequest(sessionId, request);
    }

    /**
     * Handle a batch of JSON-RPC requests.
     */
    List<JsonRpcResponse> handleBatch(String sessionId, List<JsonRpcRequest> requests);

    /**
     * Handle a batch of JSON-RPC requests with an explicit protocol era.
     */
    default List<JsonRpcResponse> handleBatch(String sessionId, ProtocolEra era,
                                                 List<JsonRpcRequest> requests) {
        return handleBatch(sessionId, requests);
    }

    /**
     * Called when the transport detects that a session has ended.
     */
    void endSession(String sessionId);

    /**
     * Drain any pending server-initiated notifications.
     */
    List<JsonRpcRequest> drainPendingNotifications();
}
