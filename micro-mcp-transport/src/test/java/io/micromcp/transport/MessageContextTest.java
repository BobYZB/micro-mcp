package io.micromcp.transport;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for MessageContext — transport-layer message envelope.
 */
public class MessageContextTest {

    @Test
    public void testConstructorSetsAllFields() {
        Map<String, String> headers = new HashMap<String, String>();
        headers.put("Content-Type", "application/json");
        long now = System.currentTimeMillis();

        MessageContext ctx = new MessageContext("session-1", "{}", headers, now);

        assertEquals("session-1", ctx.getSessionId());
        assertEquals("{}", ctx.getRawMessage());
        assertEquals("application/json", ctx.getHeaders().get("Content-Type"));
        assertEquals(now, ctx.getTimestamp());
    }

    @Test
    public void testHeadersAreAccessible() {
        Map<String, String> headers = new HashMap<String, String>();
        headers.put("X-Custom", "value");

        MessageContext ctx = new MessageContext("s1", "msg", headers, 0L);

        assertEquals("value", ctx.getHeaders().get("X-Custom"));
    }

    @Test
    public void testNullHeadersAllowed() {
        MessageContext ctx = new MessageContext("s1", "msg", null, 0L);

        assertNull(ctx.getHeaders());
    }

    @Test
    public void testEmptyRawMessage() {
        MessageContext ctx = new MessageContext("s1", "", null, 0L);

        assertEquals("", ctx.getRawMessage());
    }
}
