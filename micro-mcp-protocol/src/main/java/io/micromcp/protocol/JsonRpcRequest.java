package io.micromcp.protocol;

import java.util.Map;

/**
 * JSON-RPC 2.0 request object.
 * The {@code jsonrpc} field is always "2.0".
 * A notification message has a null {@code id}.
 */
public class JsonRpcRequest {

    private final String jsonrpc = "2.0";
    private Object id;
    private String method;
    private Map<String, Object> params;

    public String getJsonrpc() {
        return jsonrpc;
    }

    public Object getId() {
        return id;
    }

    public void setId(Object id) {
        this.id = id;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public Map<String, Object> getParams() {
        return params;
    }

    public void setParams(Map<String, Object> params) {
        this.params = params;
    }
}
