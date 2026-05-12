package io.micromcp.protocol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;

import java.util.Map;

/**
 * Gson-based codec for JSON-RPC 2.0 encode/decode.
 */
public class JsonRpcCodec {

    private final Gson gson;
    private final Gson gsonWithNulls;

    public JsonRpcCodec() {
        this.gson = new GsonBuilder().create();
        this.gsonWithNulls = new GsonBuilder().serializeNulls().create();
    }

    /**
     * Decode a JSON string into a {@link JsonRpcRequest}.
     *
     * @throws JsonRpcException with PARSE_ERROR if the JSON is invalid,
     *                          or INVALID_REQUEST if the method field is missing
     */
    public JsonRpcRequest decodeRequest(String json) throws JsonRpcException {
        if (json == null || json.isEmpty()) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.PARSE_ERROR, "Request is null or empty"));
        }

        JsonObject obj;
        try {
            obj = gson.fromJson(json, JsonObject.class);
        } catch (JsonParseException e) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.PARSE_ERROR, "Parse error: " + e.getMessage()));
        }

        if (obj == null) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.PARSE_ERROR, "Parse error: null JSON object"));
        }

        // method is required
        if (!obj.has("method") || obj.get("method").isJsonNull()) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.INVALID_REQUEST, "Missing required field: method"));
        }

        JsonRpcRequest request = new JsonRpcRequest();

        // id (optional — notifications have no id)
        if (obj.has("id") && !obj.get("id").isJsonNull()) {
            JsonElement idEl = obj.get("id");
            if (idEl.isJsonPrimitive()) {
                JsonPrimitive prim = idEl.getAsJsonPrimitive();
                if (prim.isNumber()) {
                    request.setId(prim.getAsNumber());
                } else {
                    request.setId(prim.getAsString());
                }
            }
        }

        request.setMethod(obj.get("method").getAsString());

        // params (optional)
        if (obj.has("params") && !obj.get("params").isJsonNull()) {
            @SuppressWarnings("unchecked")
            Map<String, Object> params = gson.fromJson(obj.get("params"), Map.class);
            request.setParams(params);
        }

        return request;
    }

    /**
     * Encode a {@link JsonRpcResponse} to a JSON string.
     *
     * <p>Per JSON-RPC 2.0 spec: result and error are mutually exclusive.
     * Null fields are omitted, except {@code id} which is always present (may be null).
     */
    public String encodeResponse(JsonRpcResponse response) {
        com.google.gson.JsonObject obj = new com.google.gson.JsonObject();
        obj.addProperty("jsonrpc", "2.0");
        // id is always present; may be null per spec (e.g. parse error responses)
        if (response.getId() == null) {
            obj.add("id", com.google.gson.JsonNull.INSTANCE);
        } else {
            obj.add("id", gson.toJsonTree(response.getId()));
        }
        // result and error are mutually exclusive — omit the null one
        if (response.getError() != null) {
            obj.add("error", gson.toJsonTree(response.getError()));
        } else {
            obj.add("result", gson.toJsonTree(response.getResult()));
        }
        return gsonWithNulls.toJson(obj);
    }

    /**
     * Encode a {@link JsonRpcRequest} to a JSON string.
     */
    public String encodeRequest(JsonRpcRequest request) {
        return gson.toJson(request);
    }
}
