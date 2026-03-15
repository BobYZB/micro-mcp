package io.micromcp.protocol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;

public class JsonRpcCodec {
    private final Gson gson;

    public JsonRpcCodec() {
        this.gson = new GsonBuilder().create();
    }

    public JsonRpcRequest decodeRequest(String json) throws JsonRpcException {
        try {
            JsonRpcRequest request = gson.fromJson(json, JsonRpcRequest.class);
            if (request == null || request.getMethod() == null || request.getJsonrpc() == null) {
                throw new JsonRpcException(JsonRpcError.INVALID_REQUEST, "Invalid JSON-RPC request");
            }
            return request;
        } catch (JsonSyntaxException e) {
            throw new JsonRpcException(JsonRpcError.PARSE_ERROR, "JSON parse error", e);
        }
    }

    public String encodeResponse(JsonRpcResponse response) {
        return gson.toJson(response);
    }

    public String encodeRequest(JsonRpcRequest request) {
        return gson.toJson(request);
    }
}
