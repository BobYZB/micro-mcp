package io.micromcp.protocol;

import java.util.HashMap;
import java.util.Map;

public class McpProtocolHandler {
    private final Map<String, MethodHandler> handlers = new HashMap<String, MethodHandler>();

    public void registerHandler(String method, MethodHandler handler) {
        handlers.put(method, handler);
    }

    public JsonRpcResponse handleRequest(JsonRpcRequest request) {
        JsonRpcResponse response = new JsonRpcResponse();
        response.setId(request.getId());

        try {
            MethodHandler handler = handlers.get(request.getMethod());
            if (handler == null) {
                response.setError(new JsonRpcError(JsonRpcError.METHOD_NOT_FOUND, "Method not found: " + request.getMethod()));
                return response;
            }

            Object result = handler.handle(request.getParams());
            response.setResult(result);
        } catch (JsonRpcException e) {
            response.setError(new JsonRpcError(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            response.setError(new JsonRpcError(JsonRpcError.INTERNAL_ERROR, "Internal error: " + e.getMessage()));
        }

        return response;
    }
}
