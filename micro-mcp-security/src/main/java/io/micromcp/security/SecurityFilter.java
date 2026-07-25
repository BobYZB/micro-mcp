package io.micromcp.security;

import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.protocol.JsonRpcResponse;
import io.micromcp.transport.MessageContext;

/**
 * Security filter that participates in a {@link SecurityFilterChain}.
 */
public interface SecurityFilter {

    /**
     * Returns the filter order. Lower values execute earlier.
     */
    int getOrder();

    /**
     * Filters an incoming JSON-RPC request.
     *
     * @param context the transport context
     * @param request the decoded JSON-RPC request
     * @param chain   the remaining chain
     * @return the JSON-RPC response, or null for notifications
     * @throws JsonRpcException to short-circuit with an error response
     */
    JsonRpcResponse filter(MessageContext context, JsonRpcRequest request, FilterChain chain)
            throws JsonRpcException;
}
