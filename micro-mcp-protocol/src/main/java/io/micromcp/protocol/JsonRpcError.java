package io.micromcp.protocol;

/**
 * JSON-RPC 2.0 error object with standard error codes.
 */
public class JsonRpcError {

    /** JSON parse error. */
    public static final int PARSE_ERROR = -32700;

    /** Invalid JSON-RPC request. */
    public static final int INVALID_REQUEST = -32600;

    /** Method not found. */
    public static final int METHOD_NOT_FOUND = -32601;

    /** Invalid method parameters. */
    public static final int INVALID_PARAMS = -32602;

    /** Internal error. */
    public static final int INTERNAL_ERROR = -32603;

    private final int code;
    private final String message;
    private final Object data;

    public JsonRpcError(int code, String message) {
        this(code, message, null);
    }

    public JsonRpcError(int code, String message, Object data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public Object getData() {
        return data;
    }
}
