package io.micromcp.core;

import org.junit.Test;
import static org.junit.Assert.*;

public class McpExceptionTest {

    @Test
    public void testMessageConstructor() {
        McpException ex = new McpException("test error");
        assertEquals("test error", ex.getMessage());
        assertNull(ex.getCause());
    }

    @Test
    public void testMessageAndCauseConstructor() {
        RuntimeException cause = new RuntimeException("root cause");
        McpException ex = new McpException("wrapped", cause);
        assertEquals("wrapped", ex.getMessage());
        assertSame(cause, ex.getCause());
    }

    @Test
    public void testIsException() {
        McpException ex = new McpException("test");
        assertTrue(ex instanceof Exception);
    }
}
