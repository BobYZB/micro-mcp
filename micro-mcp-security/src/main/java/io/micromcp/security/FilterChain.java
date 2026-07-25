package io.micromcp.security;

import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.protocol.JsonRpcResponse;
import io.micromcp.transport.MessageContext;

/**
 * Chain context passed to {@link SecurityFilter}s. Filters use the attribute bag
 * to share per-request state (e.g. the {@link SecurityContext}).
 */
public interface FilterChain {

    /**
     * Proceeds to the next filter or the terminal handler.
     */
    JsonRpcResponse proceed(MessageContext context, JsonRpcRequest request);

    /**
     * Returns a chain attribute, or null if absent.
     */
    Object getAttribute(String name);

    /**
     * Sets a chain attribute.
     */
    void setAttribute(String name, Object value);
}
