package io.micromcp.protocol;

import io.micromcp.core.ProtocolEra;

import java.util.List;

/**
 * Routes JSON-RPC requests to a legacy or modern protocol handler based on the
 * detected {@link ProtocolEra}.
 */
public class EraRoutingProtocolHandler implements ProtocolHandler {

    private final ProtocolHandler legacyHandler;
    private final ProtocolHandler modernHandler;

    public EraRoutingProtocolHandler(ProtocolHandler legacyHandler, ProtocolHandler modernHandler) {
        this.legacyHandler = legacyHandler;
        this.modernHandler = modernHandler;
    }

    @Override
    public JsonRpcResponse handleRequest(String sessionId, JsonRpcRequest request) {
        return legacyHandler.handleRequest(sessionId, request);
    }

    @Override
    public JsonRpcResponse handleRequest(String sessionId, ProtocolEra era, JsonRpcRequest request) {
        if (era == ProtocolEra.MODERN) {
            return modernHandler.handleRequest(sessionId, request);
        }
        return legacyHandler.handleRequest(sessionId, request);
    }

    @Override
    public List<JsonRpcResponse> handleBatch(String sessionId, List<JsonRpcRequest> requests) {
        return legacyHandler.handleBatch(sessionId, requests);
    }

    @Override
    public List<JsonRpcResponse> handleBatch(String sessionId, ProtocolEra era,
                                                 List<JsonRpcRequest> requests) {
        if (era == ProtocolEra.MODERN) {
            return modernHandler.handleBatch(sessionId, requests);
        }
        return legacyHandler.handleBatch(sessionId, requests);
    }

    @Override
    public void endSession(String sessionId) {
        legacyHandler.endSession(sessionId);
        modernHandler.endSession(sessionId);
    }

    @Override
    public List<JsonRpcRequest> drainPendingNotifications() {
        return legacyHandler.drainPendingNotifications();
    }
}
