package io.micromcp.protocol;

import org.junit.Test;
import java.util.HashMap;
import static org.junit.Assert.*;

public class McpProtocolHandlerTest {

    @Test
    public void testMethodNotFound() {
        McpProtocolHandler handler = new McpProtocolHandler();
        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(1);
        request.setMethod("unknown");

        JsonRpcResponse response = handler.handleRequest(request);
        assertNotNull(response.getError());
        assertEquals(JsonRpcError.METHOD_NOT_FOUND, response.getError().getCode());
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
}
