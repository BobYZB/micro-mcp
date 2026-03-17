package io.micromcp.protocol.handler;

import org.junit.Test;
import java.util.HashMap;
import java.util.Map;
import static org.junit.Assert.*;

public class PingHandlerTest {

    @Test
    public void testReturnsEmptyMap() throws Exception {
        PingHandler handler = new PingHandler();
        Object result = handler.handle(new HashMap<>());
        assertNotNull(result);
        assertTrue(result instanceof Map);
        assertTrue(((Map) result).isEmpty());
    }

    @Test
    public void testNullParamsAllowed() throws Exception {
        PingHandler handler = new PingHandler();
        Object result = handler.handle(null);
        assertNotNull(result);
    }
}
