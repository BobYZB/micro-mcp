package io.micromcp.protocol;

import org.junit.Test;
import static org.junit.Assert.*;

public class JsonRpcCodecTest {

    @Test
    public void testDecodeValidRequest() throws Exception {
        JsonRpcCodec codec = new JsonRpcCodec();
        String json = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\",\"params\":{}}";
        JsonRpcRequest request = codec.decodeRequest(json);
        assertEquals("2.0", request.getJsonrpc());
        assertEquals(1.0, ((Number) request.getId()).doubleValue(), 0.001);
        assertEquals("tools/list", request.getMethod());
    }

    @Test
    public void testDecodeInvalidJson() {
        JsonRpcCodec codec = new JsonRpcCodec();
        try {
            codec.decodeRequest("{invalid json}");
            fail("Should throw JsonRpcException");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.PARSE_ERROR, e.getCode());
        }
    }

    @Test
    public void testDecodeMissingMethod() {
        JsonRpcCodec codec = new JsonRpcCodec();
        try {
            codec.decodeRequest("{\"jsonrpc\":\"2.0\",\"id\":1}");
            fail("Should throw JsonRpcException");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_REQUEST, e.getCode());
        }
    }

    @Test
    public void testDecodeNullJson() {
        JsonRpcCodec codec = new JsonRpcCodec();
        try {
            codec.decodeRequest("null");
            fail("Should throw JsonRpcException");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_REQUEST, e.getCode());
        }
    }

    @Test
    public void testEncodeResponse() {
        JsonRpcCodec codec = new JsonRpcCodec();
        JsonRpcResponse response = new JsonRpcResponse();
        response.setId(1);
        response.setResult("ok");
        String json = codec.encodeResponse(response);
        assertTrue(json.contains("\"id\":1"));
        assertTrue(json.contains("\"result\":\"ok\""));
    }

    @Test
    public void testEncodeResponseWithError() {
        JsonRpcCodec codec = new JsonRpcCodec();
        JsonRpcResponse response = new JsonRpcResponse();
        response.setId(1);
        response.setError(new JsonRpcError(JsonRpcError.METHOD_NOT_FOUND, "not found"));
        String json = codec.encodeResponse(response);
        assertTrue(json.contains("\"error\""));
        assertTrue(json.contains("-32601"));
    }

    @Test
    public void testEncodeRequest() {
        JsonRpcCodec codec = new JsonRpcCodec();
        JsonRpcRequest request = new JsonRpcRequest();
        request.setJsonrpc("2.0");
        request.setId(5);
        request.setMethod("tools/list");
        String json = codec.encodeRequest(request);
        assertTrue(json.contains("\"method\":\"tools/list\""));
        assertTrue(json.contains("\"id\":5"));
    }

    @Test
    public void testDecodeRequestWithParams() throws Exception {
        JsonRpcCodec codec = new JsonRpcCodec();
        String json = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\",\"params\":{\"name\":\"my_tool\"}}";
        JsonRpcRequest request = codec.decodeRequest(json);
        assertNotNull(request.getParams());
        assertEquals("my_tool", request.getParams().get("name"));
    }

    @Test
    public void testRoundTrip() throws Exception {
        JsonRpcCodec codec = new JsonRpcCodec();
        JsonRpcRequest original = new JsonRpcRequest();
        original.setJsonrpc("2.0");
        original.setId(99);
        original.setMethod("ping");
        String encoded = codec.encodeRequest(original);
        JsonRpcRequest decoded = codec.decodeRequest(encoded);
        assertEquals(original.getMethod(), decoded.getMethod());
        assertEquals(original.getJsonrpc(), decoded.getJsonrpc());
    }

    @Test
    public void testDecodeEmptyJsonObject() {
        JsonRpcCodec codec = new JsonRpcCodec();
        try {
            codec.decodeRequest("{}");
            fail("Should throw JsonRpcException");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_REQUEST, e.getCode());
        }
    }
}
