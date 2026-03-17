package io.micromcp.protocol;

import org.junit.Test;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;

public class McpProtocolHandlerTest {

    @Test
    public void testMethodNotFound() {
        McpProtocolHandler handler = new McpProtocolHandler();
        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(1);
        request.setMethod("unknown/method");

        JsonRpcResponse response = handler.handleRequest(request);
        assertNotNull(response.getError());
        assertEquals(JsonRpcError.METHOD_NOT_FOUND, response.getError().getCode());
        assertNull(response.getResult());
    }

    @Test
    public void testHandlerSuccess() {
        McpProtocolHandler handler = new McpProtocolHandler();
        handler.registerHandler("ping", params -> new HashMap<String, Object>());

        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(1);
        request.setMethod("ping");

        JsonRpcResponse response = handler.handleRequest(request);
        assertNull(response.getError());
        assertNotNull(response.getResult());
    }

    @Test
    public void testResponseIdMatchesRequest() {
        McpProtocolHandler handler = new McpProtocolHandler();
        handler.registerHandler("ping", params -> "pong");

        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(42);
        request.setMethod("ping");

        JsonRpcResponse response = handler.handleRequest(request);
        assertEquals(42, ((Number) response.getId()).intValue());
    }

    @Test
    public void testHandlerThrowsJsonRpcException() {
        McpProtocolHandler handler = new McpProtocolHandler();
        handler.registerHandler("fail", params -> {
            throw new JsonRpcException(JsonRpcError.INVALID_PARAMS, "bad params");
        });

        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(1);
        request.setMethod("fail");

        JsonRpcResponse response = handler.handleRequest(request);
        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_PARAMS, response.getError().getCode());
        assertTrue(response.getError().getMessage().contains("bad params"));
    }

    @Test
    public void testHandlerThrowsUnexpectedException() {
        McpProtocolHandler handler = new McpProtocolHandler();
        handler.registerHandler("boom", params -> {
            throw new RuntimeException("unexpected");
        });

        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(1);
        request.setMethod("boom");

        JsonRpcResponse response = handler.handleRequest(request);
        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INTERNAL_ERROR, response.getError().getCode());
    }

    @Test
    public void testHandlerOverwrite() {
        McpProtocolHandler handler = new McpProtocolHandler();
        handler.registerHandler("test", params -> "first");
        handler.registerHandler("test", params -> "second");

        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(1);
        request.setMethod("test");

        JsonRpcResponse response = handler.handleRequest(request);
        assertEquals("second", response.getResult());
    }

    @Test
    public void testParamsPassedToHandler() {
        McpProtocolHandler handler = new McpProtocolHandler();
        final Map[] captured = new Map[1];
        handler.registerHandler("echo", params -> {
            captured[0] = params;
            return params;
        });

        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(1);
        request.setMethod("echo");
        Map<String, Object> params = new HashMap<>();
        params.put("key", "value");
        request.setParams(params);

        handler.handleRequest(request);
        assertNotNull(captured[0]);
        assertEquals("value", captured[0].get("key"));
    }
}
