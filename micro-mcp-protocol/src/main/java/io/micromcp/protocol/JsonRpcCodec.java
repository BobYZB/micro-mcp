package io.micromcp.protocol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;

import java.util.ArrayList;
import java.util.List;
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
     *                          or INVALID_REQUEST if the request is not valid JSON-RPC 2.0
     */
    public JsonRpcRequest decodeRequest(String json) throws JsonRpcException {
        if (json == null || json.isEmpty()) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.PARSE_ERROR, "Request is null or empty"));
        }

        JsonElement element;
        try {
            element = gson.fromJson(json, JsonElement.class);
        } catch (JsonParseException e) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.PARSE_ERROR, "Parse error: " + e.getMessage()));
        }

        if (element == null || element.isJsonNull()) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.PARSE_ERROR, "Parse error: null JSON object"));
        }
        if (!element.isJsonObject()) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.INVALID_REQUEST, "Request must be a JSON object"));
        }
        return validateRequestObject(element.getAsJsonObject());
    }

    public List<JsonRpcRequest> decodeRequests(String json) throws JsonRpcException {
        List<JsonRpcBatchEntry> entries = decodeBatch(json);
        List<JsonRpcRequest> requests = new ArrayList<JsonRpcRequest>();
        for (JsonRpcBatchEntry entry : entries) {
            if (!entry.isValid()) {
                throw new JsonRpcException(entry.getError());
            }
            requests.add(entry.getRequest());
        }
        return requests;
    }

    /**
     * Decode a JSON string as a batch of JSON-RPC requests.
     *
     * <p>Valid request objects become {@link JsonRpcBatchEntry#valid} entries;
     * invalid elements become {@link JsonRpcBatchEntry#invalid} entries so the
     * caller can produce per-element error responses instead of failing the whole
     * batch.
     *
     * @throws JsonRpcException with PARSE_ERROR for malformed JSON, or
     *                          INVALID_REQUEST for an empty batch
     */
    public List<JsonRpcBatchEntry> decodeBatch(String json) throws JsonRpcException {
        if (json == null || json.isEmpty()) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.PARSE_ERROR, "Request is null or empty"));
        }

        JsonElement element;
        try {
            element = gson.fromJson(json, JsonElement.class);
        } catch (JsonParseException e) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.PARSE_ERROR, "Parse error: " + e.getMessage()));
        }

        if (element == null || element.isJsonNull()) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.PARSE_ERROR, "Parse error: null JSON"));
        }

        if (element.isJsonArray()) {
            JsonArray array = element.getAsJsonArray();
            if (array.size() == 0) {
                throw new JsonRpcException(new JsonRpcError(JsonRpcError.INVALID_REQUEST, "Batch request cannot be empty"));
            }
            List<JsonRpcBatchEntry> entries = new ArrayList<JsonRpcBatchEntry>();
            for (JsonElement item : array) {
                entries.add(decodeBatchItem(item));
            }
            return entries;
        }

        if (element.isJsonObject()) {
            List<JsonRpcBatchEntry> entries = new ArrayList<JsonRpcBatchEntry>();
            entries.add(decodeBatchItem(element));
            return entries;
        }

        throw new JsonRpcException(new JsonRpcError(JsonRpcError.INVALID_REQUEST, "Request must be a JSON object"));
    }

    private JsonRpcBatchEntry decodeBatchItem(JsonElement element) {
        if (!element.isJsonObject()) {
            return JsonRpcBatchEntry.invalid(
                    new JsonRpcError(JsonRpcError.INVALID_REQUEST, "Batch item must be an object"),
                    null);
        }
        JsonObject obj = element.getAsJsonObject();
        try {
            return JsonRpcBatchEntry.valid(validateRequestObject(obj));
        } catch (JsonRpcException e) {
            return JsonRpcBatchEntry.invalid(e.getError(), extractId(obj));
        }
    }

    private JsonRpcRequest validateRequestObject(JsonObject obj) throws JsonRpcException {
        // jsonrpc is required and must be exactly "2.0"
        if (!obj.has("jsonrpc") || obj.get("jsonrpc").isJsonNull()) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.INVALID_REQUEST, "Missing required field: jsonrpc"));
        }
        if (!obj.get("jsonrpc").isJsonPrimitive()
                || !"2.0".equals(obj.get("jsonrpc").getAsString())) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.INVALID_REQUEST,
                    "Invalid jsonrpc field: expected '2.0'"));
        }

        // method is required and must be a non-empty string
        if (!obj.has("method") || obj.get("method").isJsonNull()) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.INVALID_REQUEST, "Missing required field: method"));
        }
        if (!obj.get("method").isJsonPrimitive() || !obj.get("method").getAsJsonPrimitive().isString()) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.INVALID_REQUEST, "Field 'method' must be a string"));
        }
        String method = obj.get("method").getAsString();
        if (method.isEmpty()) {
            throw new JsonRpcException(new JsonRpcError(JsonRpcError.INVALID_REQUEST, "Field 'method' cannot be empty"));
        }

        // id (optional — notifications have no id) must be string/number/null
        if (obj.has("id")) {
            JsonElement idEl = obj.get("id");
            if (!idEl.isJsonNull() && !isValidId(idEl)) {
                throw new JsonRpcException(new JsonRpcError(JsonRpcError.INVALID_REQUEST,
                        "Field 'id' must be a string, number, or null"));
            }
        }

        // params (optional) must be an object or null
        if (obj.has("params")) {
            JsonElement paramsEl = obj.get("params");
            if (!paramsEl.isJsonNull() && !paramsEl.isJsonObject()) {
                throw new JsonRpcException(new JsonRpcError(JsonRpcError.INVALID_REQUEST,
                        "Field 'params' must be an object"));
            }
        }

        JsonRpcRequest request = new JsonRpcRequest();

        if (obj.has("id") && !obj.get("id").isJsonNull()) {
            JsonElement idEl = obj.get("id");
            JsonPrimitive prim = idEl.getAsJsonPrimitive();
            if (prim.isNumber()) {
                request.setId(prim.getAsNumber());
            } else {
                request.setId(prim.getAsString());
            }
        }

        request.setMethod(method);

        if (obj.has("params") && !obj.get("params").isJsonNull()) {
            @SuppressWarnings("unchecked")
            Map<String, Object> params = gson.fromJson(obj.get("params"), Map.class);
            request.setParams(params);
        }

        return request;
    }

    private boolean isValidId(JsonElement element) {
        if (!element.isJsonPrimitive()) {
            return false;
        }
        JsonPrimitive primitive = element.getAsJsonPrimitive();
        return primitive.isString() || primitive.isNumber();
    }

    private Object extractId(JsonObject obj) {
        if (!obj.has("id")) {
            return null;
        }
        JsonElement idEl = obj.get("id");
        if (idEl.isJsonNull()) {
            return null;
        }
        if (!idEl.isJsonPrimitive()) {
            return null;
        }
        JsonPrimitive prim = idEl.getAsJsonPrimitive();
        if (prim.isNumber()) {
            return prim.getAsNumber();
        }
        if (prim.isString()) {
            return prim.getAsString();
        }
        return null;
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

    public String encodeResponses(List<JsonRpcResponse> responses) {
        return gsonWithNulls.toJson(responses);
    }

    /**
     * Encode a {@link JsonRpcRequest} to a JSON string.
     */
    public String encodeRequest(JsonRpcRequest request) {
        return gson.toJson(request);
    }
}
