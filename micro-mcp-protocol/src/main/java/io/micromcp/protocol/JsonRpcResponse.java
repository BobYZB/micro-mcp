package io.micromcp.protocol;

/**
 * JSON-RPC 2.0 response object.
 * Either {@code result} or {@code error} is set, never both.
 */
public class JsonRpcResponse {

    private final String jsonrpc = "2.0";
    private Object id;
    private Object result;
    private JsonRpcError error;

    public String getJsonrpc() {
        return jsonrpc;
    }

    public Object getId() {
        return id;
    }

    public void setId(Object id) {
        this.id = id;
    }

    public Object getResult() {
        return result;
    }

    public void setResult(Object result) {
        this.result = result;
    }

    public JsonRpcError getError() {
        return error;
    }

    public void setError(JsonRpcError error) {
        this.error = error;
    }
}
