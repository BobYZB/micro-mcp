package io.micromcp.protocol;

import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for JsonRpcCodec — Gson-based encode/decode.
 */
public class JsonRpcCodecTest {

    private JsonRpcCodec codec;

    @Before
    public void setUp() {
        codec = new JsonRpcCodec();
    }

    // --- decodeRequest ---

    @Test
    public void testDecodeValidRequest() throws JsonRpcException {
        String json = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\",\"params\":{}}";

        JsonRpcRequest request = codec.decodeRequest(json);

        assertEquals("2.0", request.getJsonrpc());
        assertEquals("tools/list", request.getMethod());
        assertNotNull(request.getId());
    }

    @Test
    public void testDecodeRequestWithStringId() throws JsonRpcException {
        String json = "{\"jsonrpc\":\"2.0\",\"id\":\"req-1\",\"method\":\"ping\"}";

        JsonRpcRequest request = codec.decodeRequest(json);

        assertEquals("req-1", request.getId().toString());
        assertEquals("ping", request.getMethod());
    }

    @Test
    public void testDecodeRequestWithNullId() throws JsonRpcException {
        // null id = notification
        String json = "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/progress\",\"params\":{}}";

        JsonRpcRequest request = codec.decodeRequest(json);

        assertNull(request.getId());
        assertEquals("notifications/progress", request.getMethod());
    }

    @Test
    public void testDecodeRequestWithParams() throws JsonRpcException {
        String json = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\",\"params\":{\"name\":\"calculator\",\"arguments\":{}}}";

        JsonRpcRequest request = codec.decodeRequest(json);

        assertNotNull(request.getParams());
        assertEquals("calculator", request.getParams().get("name"));
    }

    @Test
    public void testDecodeRequestWithNoParams() throws JsonRpcException {
        String json = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}";

        JsonRpcRequest request = codec.decodeRequest(json);

        assertNull(request.getParams());
    }

    @Test
    public void testDecodeBatchRequests() throws JsonRpcException {
        String json = "[{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"},"
                + "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}]";

        List<JsonRpcRequest> requests = codec.decodeRequests(json);

        assertEquals(2, requests.size());
        assertEquals("ping", requests.get(0).getMethod());
        assertEquals("tools/list", requests.get(1).getMethod());
    }

    @Test
    public void testDecodeSingleAsRequestList() throws JsonRpcException {
        List<JsonRpcRequest> requests = codec.decodeRequests("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}");

        assertEquals(1, requests.size());
        assertEquals("ping", requests.get(0).getMethod());
    }

    @Test
    public void testDecodeEmptyBatchReturnsInvalidRequest() {
        try {
            codec.decodeRequests("[]");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_REQUEST, e.getError().getCode());
        }
    }

    @Test(expected = JsonRpcException.class)
    public void testDecodeInvalidJsonThrowsJsonRpcException() throws JsonRpcException {
        codec.decodeRequest("not-valid-json");
    }

    @Test
    public void testDecodeInvalidJsonReturnsParseError() {
        try {
            codec.decodeRequest("{broken json");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.PARSE_ERROR, e.getError().getCode());
        }
    }

    @Test(expected = JsonRpcException.class)
    public void testDecodeMissingMethodThrowsException() throws JsonRpcException {
        // method is required in JSON-RPC 2.0
        codec.decodeRequest("{\"jsonrpc\":\"2.0\",\"id\":1}");
    }

    @Test
    public void testDecodeMissingMethodReturnsInvalidRequest() {
        try {
            codec.decodeRequest("{\"jsonrpc\":\"2.0\",\"id\":1}");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_REQUEST, e.getError().getCode());
        }
    }

    @Test(expected = JsonRpcException.class)
    public void testDecodeEmptyStringThrowsException() throws JsonRpcException {
        codec.decodeRequest("");
    }

    @Test(expected = JsonRpcException.class)
    public void testDecodeNullThrowsException() throws JsonRpcException {
        codec.decodeRequest(null);
    }

    @Test
    public void testDecodeMissingJsonrpcReturnsInvalidRequest() {
        try {
            codec.decodeRequest("{\"id\":1,\"method\":\"ping\"}");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_REQUEST, e.getError().getCode());
            assertTrue(e.getError().getMessage().contains("jsonrpc"));
        }
    }

    @Test
    public void testDecodeWrongJsonrpcVersionReturnsInvalidRequest() {
        try {
            codec.decodeRequest("{\"jsonrpc\":\"1.0\",\"id\":1,\"method\":\"ping\"}");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_REQUEST, e.getError().getCode());
        }
    }

    @Test
    public void testDecodeMethodNotStringReturnsInvalidRequest() {
        try {
            codec.decodeRequest("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":123}");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_REQUEST, e.getError().getCode());
            assertTrue(e.getError().getMessage().contains("method"));
        }
    }

    @Test
    public void testDecodeEmptyMethodReturnsInvalidRequest() {
        try {
            codec.decodeRequest("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"\"}");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_REQUEST, e.getError().getCode());
        }
    }

    @Test
    public void testDecodeParamsNotObjectReturnsInvalidRequest() {
        try {
            codec.decodeRequest("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\",\"params\":[]}");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_REQUEST, e.getError().getCode());
            assertTrue(e.getError().getMessage().contains("params"));
        }
    }

    @Test
    public void testDecodeIdObjectReturnsInvalidRequest() {
        try {
            codec.decodeRequest("{\"jsonrpc\":\"2.0\",\"id\":{\"x\":1},\"method\":\"ping\"}");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_REQUEST, e.getError().getCode());
            assertTrue(e.getError().getMessage().contains("id"));
        }
    }

    @Test
    public void testDecodeIdArrayReturnsInvalidRequest() {
        try {
            codec.decodeRequest("{\"jsonrpc\":\"2.0\",\"id\":[1],\"method\":\"ping\"}");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_REQUEST, e.getError().getCode());
        }
    }

    // --- encodeResponse ---

    @Test
    public void testEncodeSuccessResponse() {
        JsonRpcResponse response = new JsonRpcResponse();
        response.setId(1);
        Map<String, Object> result = new HashMap<String, Object>();
        result.put("status", "ok");
        response.setResult(result);

        String json = codec.encodeResponse(response);

        assertNotNull(json);
        assertTrue(json.contains("\"jsonrpc\""));
        assertTrue(json.contains("\"2.0\""));
        assertTrue(json.contains("\"result\""));
        assertTrue(json.contains("\"status\""));
        assertTrue(json.contains("ok"));
    }

    @Test
    public void testEncodeErrorResponse() {
        JsonRpcResponse response = new JsonRpcResponse();
        response.setId(1);
        response.setError(new JsonRpcError(JsonRpcError.METHOD_NOT_FOUND, "Method not found"));

        String json = codec.encodeResponse(response);

        assertNotNull(json);
        assertTrue(json.contains("\"error\""));
        assertTrue(json.contains("-32601"));
        assertTrue(json.contains("Method not found"));
    }

    @Test
    public void testEncodeResponseWithNullIdPreservesNull() {
        // JSON-RPC 2.0 spec: error responses to parse errors have null id
        JsonRpcResponse response = new JsonRpcResponse();
        response.setId(null);
        response.setError(new JsonRpcError(JsonRpcError.PARSE_ERROR, "Parse error"));

        String json = codec.encodeResponse(response);

        assertNotNull(json);
        assertTrue(json.contains("\"id\""));
        assertTrue(json.contains("null"));
    }

    @Test
    public void testEncodeBatchResponses() {
        JsonRpcResponse first = new JsonRpcResponse();
        first.setId(1);
        first.setResult("one");
        JsonRpcResponse second = new JsonRpcResponse();
        second.setId(2);
        second.setResult("two");

        String json = codec.encodeResponses(java.util.Arrays.asList(first, second));

        assertTrue(json.startsWith("["));
        assertTrue(json.contains("\"one\""));
        assertTrue(json.contains("\"two\""));
    }

    // --- encodeRequest ---

    @Test
    public void testEncodeRequest() {
        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(1);
        request.setMethod("tools/list");

        String json = codec.encodeRequest(request);

        assertNotNull(json);
        assertTrue(json.contains("\"jsonrpc\""));
        assertTrue(json.contains("\"2.0\""));
        assertTrue(json.contains("\"method\""));
        assertTrue(json.contains("tools/list"));
    }

    @Test
    public void testEncodeRequestPreservesParams() {
        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(1);
        request.setMethod("tools/call");
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "my_tool");
        request.setParams(params);

        String json = codec.encodeRequest(request);

        assertTrue(json.contains("my_tool"));
    }

    // --- round-trip ---

    @Test
    public void testDecodeEncodeRoundTrip() throws JsonRpcException {
        String original = "{\"jsonrpc\":\"2.0\",\"id\":99,\"method\":\"ping\"}";

        JsonRpcRequest decoded = codec.decodeRequest(original);
        String reEncoded = codec.encodeRequest(decoded);

        assertTrue(reEncoded.contains("\"jsonrpc\""));
        assertTrue(reEncoded.contains("ping"));
    }
}
