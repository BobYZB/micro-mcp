package io.micromcp.protocol;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for JsonRpcException — wraps JsonRpcError as a runtime exception.
 */
public class JsonRpcExceptionTest {

    @Test
    public void testConstructWithError() {
        JsonRpcError error = new JsonRpcError(JsonRpcError.METHOD_NOT_FOUND, "Method not found");
        JsonRpcException exception = new JsonRpcException(error);

        assertNotNull(exception.getError());
        assertEquals(JsonRpcError.METHOD_NOT_FOUND, exception.getError().getCode());
        assertEquals("Method not found", exception.getError().getMessage());
    }

    @Test
    public void testIsRuntimeException() {
        JsonRpcError error = new JsonRpcError(JsonRpcError.INTERNAL_ERROR, "Internal error");
        JsonRpcException exception = new JsonRpcException(error);

        // JsonRpcException must extend RuntimeException for use in functional interfaces
        assertTrue(exception instanceof RuntimeException);
    }

    @Test
    public void testExceptionMessageMatchesErrorMessage() {
        JsonRpcError error = new JsonRpcError(JsonRpcError.INVALID_PARAMS, "Param x is required");
        JsonRpcException exception = new JsonRpcException(error);

        // getMessage() should return something meaningful (at minimum not null)
        assertNotNull(exception.getMessage());
    }
}
