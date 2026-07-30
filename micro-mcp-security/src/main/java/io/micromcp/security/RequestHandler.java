package io.micromcp.security;

import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.protocol.JsonRpcResponse;
import io.micromcp.transport.MessageContext;

/**
 * Terminal handler invoked by a {@link SecurityFilterChain} when all filters pass.
 */
public interface RequestHandler {

    /**
     * Handles the JSON-RPC request and returns a response (or null for notifications).
     */
    JsonRpcResponse handle(JsonRpcRequest request);

    /**
     * Handles the JSON-RPC request with transport context.
     *
     * <p>The default implementation ignores the context and delegates to
     * {@link #handle(JsonRpcRequest)} so existing terminal handlers remain compatible.
     *
     * @param context the transport message context
     * @param request the JSON-RPC request
     * @return the JSON-RPC response, or null for notifications
     */
    default JsonRpcResponse handle(MessageContext context, JsonRpcRequest request) {
        return handle(request);
    }
}
