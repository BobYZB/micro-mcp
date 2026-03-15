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
        assertEquals(1.0, request.getId());
        assertEquals("tools/list", request.getMethod());
    }

    @Test
    public void testDecodeInvalidJson() {
        JsonRpcCodec codec = new JsonRpcCodec();
        try {
            codec.decodeRequest("{invalid}");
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
    public void testEncodeResponse() {
        JsonRpcCodec codec = new JsonRpcCodec();
        JsonRpcResponse response = new JsonRpcResponse();
        response.setId(1);
        response.setResult("ok");

        String json = codec.encodeResponse(response);
        assertTrue(json.contains("\"id\":1"));
        assertTrue(json.contains("\"result\":\"ok\""));
    }
}
