package io.micromcp.protocol;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * Tests for JsonRpcError — error model and standard error code constants.
 */
public class JsonRpcErrorTest {

    // --- Standard error codes ---

    @Test
    public void testParseErrorCode() {
        assertEquals(-32700, JsonRpcError.PARSE_ERROR);
    }

    @Test
    public void testInvalidRequestCode() {
        assertEquals(-32600, JsonRpcError.INVALID_REQUEST);
    }

    @Test
    public void testMethodNotFoundCode() {
        assertEquals(-32601, JsonRpcError.METHOD_NOT_FOUND);
    }

    @Test
    public void testInvalidParamsCode() {
        assertEquals(-32602, JsonRpcError.INVALID_PARAMS);
    }

    @Test
    public void testInternalErrorCode() {
        assertEquals(-32603, JsonRpcError.INTERNAL_ERROR);
    }

    // --- Constructor and getters ---

    @Test
    public void testConstructorWithCodeAndMessage() {
        JsonRpcError error = new JsonRpcError(JsonRpcError.METHOD_NOT_FOUND, "Method not found");

        assertEquals(JsonRpcError.METHOD_NOT_FOUND, error.getCode());
        assertEquals("Method not found", error.getMessage());
        assertNull(error.getData());
    }

    @Test
    public void testConstructorWithCodeMessageAndData() {
        JsonRpcError error = new JsonRpcError(JsonRpcError.INVALID_PARAMS, "Invalid params", "extra info");

        assertEquals(JsonRpcError.INVALID_PARAMS, error.getCode());
        assertEquals("Invalid params", error.getMessage());
        assertEquals("extra info", error.getData());
    }

    @Test
    public void testDataCanBeNull() {
        JsonRpcError error = new JsonRpcError(JsonRpcError.INTERNAL_ERROR, "Internal error", null);

        assertNull(error.getData());
    }
}
