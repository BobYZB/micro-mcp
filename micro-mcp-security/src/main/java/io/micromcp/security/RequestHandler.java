package io.micromcp.security;

import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.protocol.JsonRpcResponse;

/**
 * Terminal handler invoked by a {@link SecurityFilterChain} when all filters pass.
 */
public interface RequestHandler {

    /**
     * Handles the JSON-RPC request and returns a response (or null for notifications).
     */
    JsonRpcResponse handle(JsonRpcRequest request);
}
