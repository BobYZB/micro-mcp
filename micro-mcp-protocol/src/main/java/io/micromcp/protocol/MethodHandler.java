package io.micromcp.protocol;

import java.util.Map;

/**
 * Functional interface for a JSON-RPC method handler.
 * Receives the parsed params map and returns a result object (serialized as JSON).
 * May throw {@link JsonRpcException} for known protocol errors.
 */
@FunctionalInterface
public interface MethodHandler {

    /**
     * Handle a JSON-RPC method call.
     *
     * @param params the method parameters (may be null if the request had no params)
     * @return the result object to include in the JSON-RPC response
     * @throws JsonRpcException if a protocol-level error occurs
     */
    Object handle(Map<String, Object> params) throws JsonRpcException;
    /**
     * Handle a JSON-RPC method call with session context.
     *
     * <p>Most handlers do not need the session ID; the default implementation
     * delegates to {@link #handle(Map)} so existing lambdas remain compatible.
     *
     * @param sessionId the session that sent the request
     * @param params the method parameters (may be null if the request had no params)
     * @return the result object to include in the JSON-RPC response
     * @throws JsonRpcException if a protocol-level error occurs
     */
    default Object handle(String sessionId, Map<String, Object> params) throws JsonRpcException {
        return handle(params);
    }
}
