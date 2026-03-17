package io.micromcp.protocol.handler;

import org.junit.Test;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;

public class InitializeHandlerTest {

    @Test
    public void testReturnsProtocolVersion() throws Exception {
        InitializeHandler handler = new InitializeHandler("test-server", "1.0.0");
        Map result = (Map) handler.handle(new HashMap<>());
        assertEquals("2024-11-05", result.get("protocolVersion"));
    }

    @Test
    public void testReturnsServerInfo() throws Exception {
        InitializeHandler handler = new InitializeHandler("my-server", "2.0.0");
        Map result = (Map) handler.handle(new HashMap<>());
        Map serverInfo = (Map) result.get("serverInfo");
        assertNotNull(serverInfo);
        assertEquals("my-server", serverInfo.get("name"));
        assertEquals("2.0.0", serverInfo.get("version"));
    }

    @Test
    public void testReturnsCapabilities() throws Exception {
        InitializeHandler handler = new InitializeHandler("s", "1");
        Map result = (Map) handler.handle(new HashMap<>());
        Map capabilities = (Map) result.get("capabilities");
        assertNotNull(capabilities);
        assertTrue(capabilities.containsKey("tools"));
        assertTrue(capabilities.containsKey("resources"));
        assertTrue(capabilities.containsKey("prompts"));
    }

    @Test
    public void testNullParamsAllowed() throws Exception {
        InitializeHandler handler = new InitializeHandler("s", "1");
        Object result = handler.handle(null);
        assertNotNull(result);
    }
}
