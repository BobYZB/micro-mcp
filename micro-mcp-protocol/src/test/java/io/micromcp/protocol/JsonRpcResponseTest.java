package io.micromcp.protocol;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * Tests for JsonRpcResponse model.
 */
public class JsonRpcResponseTest {

    @Test
    public void testJsonrpcVersionIsAlways20() {
        JsonRpcResponse response = new JsonRpcResponse();

        assertEquals("2.0", response.getJsonrpc());
    }

    @Test
    public void testSetAndGetId() {
        JsonRpcResponse response = new JsonRpcResponse();
        response.setId(1);

        assertEquals(1, response.getId());
    }

    @Test
    public void testIdCanBeStringType() {
        JsonRpcResponse response = new JsonRpcResponse();
        response.setId("req-abc");

        assertEquals("req-abc", response.getId());
    }

    @Test
    public void testSuccessResponseHasResultAndNullError() {
        JsonRpcResponse response = new JsonRpcResponse();
        response.setId(1);
        Map<String, Object> result = new HashMap<String, Object>();
        result.put("tools", new Object[0]);
        response.setResult(result);

        assertNotNull(response.getResult());
        assertNull(response.getError());
    }

    @Test
    public void testErrorResponseHasErrorAndNullResult() {
        JsonRpcResponse response = new JsonRpcResponse();
        response.setId(1);
        JsonRpcError error = new JsonRpcError(JsonRpcError.METHOD_NOT_FOUND, "Method not found");
        response.setError(error);

        assertNotNull(response.getError());
        assertNull(response.getResult());
    }

    @Test
    public void testResultAndErrorAreNullByDefault() {
        JsonRpcResponse response = new JsonRpcResponse();

        assertNull(response.getResult());
        assertNull(response.getError());
    }

    @Test
    public void testErrorCodeAndMessageAccessibleFromResponse() {
        JsonRpcError error = new JsonRpcError(JsonRpcError.INVALID_PARAMS, "Missing required param: name");
        JsonRpcResponse response = new JsonRpcResponse();
        response.setId(2);
        response.setError(error);

        assertEquals(JsonRpcError.INVALID_PARAMS, response.getError().getCode());
        assertEquals("Missing required param: name", response.getError().getMessage());
    }
}
