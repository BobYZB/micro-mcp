package io.micromcp.protocol;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * Tests for JsonRpcRequest model.
 */
public class JsonRpcRequestTest {

    @Test
    public void testJsonrpcVersionIsAlways20() {
        JsonRpcRequest request = new JsonRpcRequest();

        assertEquals("2.0", request.getJsonrpc());
    }

    @Test
    public void testSetAndGetId() {
        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(42);

        assertEquals(42, request.getId());
    }

    @Test
    public void testIdCanBeStringType() {
        JsonRpcRequest request = new JsonRpcRequest();
        request.setId("req-abc");

        assertEquals("req-abc", request.getId());
    }

    @Test
    public void testIdIsNullByDefault() {
        JsonRpcRequest request = new JsonRpcRequest();

        assertNull(request.getId());
    }

    @Test
    public void testSetAndGetMethod() {
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("tools/list");

        assertEquals("tools/list", request.getMethod());
    }

    @Test
    public void testSetAndGetParams() {
        JsonRpcRequest request = new JsonRpcRequest();
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "calculator");
        request.setParams(params);

        assertNotNull(request.getParams());
        assertEquals("calculator", request.getParams().get("name"));
    }

    @Test
    public void testParamsAreNullByDefault() {
        JsonRpcRequest request = new JsonRpcRequest();

        assertNull(request.getParams());
    }

    @Test
    public void testNotificationHasNullId() {
        // JSON-RPC 2.0: notification messages have no id
        JsonRpcRequest notification = new JsonRpcRequest();
        notification.setMethod("notifications/progress");

        assertNull(notification.getId());
        assertEquals("notifications/progress", notification.getMethod());
    }
}
