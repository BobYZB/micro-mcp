package io.micromcp.protocol;

/**
 * One element of a decoded JSON-RPC batch.
 *
 * <p>Either wraps a valid {@link JsonRpcRequest} or an {@link JsonRpcError}
 * produced while validating that element. The original {@code id} is preserved
 * so the error response can be correlated with the request.
 */
public final class JsonRpcBatchEntry {

    private final JsonRpcRequest request;
    private final JsonRpcError error;
    private final Object id;

    private JsonRpcBatchEntry(JsonRpcRequest request, JsonRpcError error, Object id) {
        this.request = request;
        this.error = error;
        this.id = id;
    }

    /**
     * Create an entry for a successfully validated request.
     */
    public static JsonRpcBatchEntry valid(JsonRpcRequest request) {
        return new JsonRpcBatchEntry(request, null, request != null ? request.getId() : null);
    }

    /**
     * Create an entry for an invalid request element.
     */
    public static JsonRpcBatchEntry invalid(JsonRpcError error, Object id) {
        return new JsonRpcBatchEntry(null, error, id);
    }

    /**
     * Returns {@code true} if this element decoded to a valid request.
     */
    public boolean isValid() {
        return request != null;
    }

    public JsonRpcRequest getRequest() {
        return request;
    }

    public JsonRpcError getError() {
        return error;
    }

    /**
     * Returns the request id, or the id extracted from the raw JSON object for
     * invalid entries.
     */
    public Object getId() {
        return id;
    }
}
