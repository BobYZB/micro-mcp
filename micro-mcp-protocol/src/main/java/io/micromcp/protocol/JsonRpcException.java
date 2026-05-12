package io.micromcp.protocol;

/**
 * Runtime exception that wraps a {@link JsonRpcError}.
 * Extends RuntimeException so it can be used inside functional interfaces (e.g. MethodHandler).
 */
public class JsonRpcException extends RuntimeException {

    private final JsonRpcError error;

    public JsonRpcException(JsonRpcError error) {
        super(error.getMessage());
        this.error = error;
    }

    public JsonRpcError getError() {
        return error;
    }
}
