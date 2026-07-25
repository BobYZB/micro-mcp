package io.micromcp.transport;

import io.micromcp.transport.sse.SseTransport;
import io.micromcp.transport.stdio.StdioTransport;
import io.micromcp.transport.streamablehttp.StreamableHttpTransport;
import io.micromcp.transport.websocket.WebSocketTransport;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Tests for {@link TransportRegistry} SPI lookup.
 */
public class TransportRegistryTest {

    @Test
    public void testAvailableTypesIncludesBuiltIns() {
        List<String> types = TransportRegistry.availableTypes();

        assertEquals(4, types.size());
        Set<String> typeSet = new HashSet<String>(types);
        assertTrue(typeSet.contains("sse"));
        assertTrue(typeSet.contains("stdio"));
        assertTrue(typeSet.contains("streamable-http"));
        assertTrue(typeSet.contains("websocket"));
    }

    @Test
    public void testCreateSseTransport() {
        TransportConfig config = new TransportConfig();
        config.setType("sse");

        McpTransport transport = TransportRegistry.create(config);

        assertNotNull(transport);
        assertTrue(transport instanceof SseTransport);
        assertEquals("sse", transport.getType());
    }

    @Test
    public void testCreateStdioTransport() {
        TransportConfig config = new TransportConfig();
        config.setType("stdio");

        McpTransport transport = TransportRegistry.create(config);

        assertNotNull(transport);
        assertTrue(transport instanceof StdioTransport);
        assertEquals("stdio", transport.getType());
    }

    @Test
    public void testCreateStreamableHttpTransport() {
        TransportConfig config = new TransportConfig();
        config.setType("streamable-http");

        McpTransport transport = TransportRegistry.create(config);

        assertNotNull(transport);
        assertTrue(transport instanceof StreamableHttpTransport);
        assertEquals("streamable-http", transport.getType());
    }

    @Test
    public void testCreateWebSocketTransport() {
        TransportConfig config = new TransportConfig();
        config.setType("websocket");

        McpTransport transport = TransportRegistry.create(config);

        assertNotNull(transport);
        assertTrue(transport instanceof WebSocketTransport);
        assertEquals("websocket", transport.getType());
    }

    @Test
    public void testCreateIsCaseInsensitive() {
        TransportConfig config = new TransportConfig();
        config.setType("SSE");

        McpTransport transport = TransportRegistry.create(config);

        assertTrue(transport instanceof SseTransport);
    }

    @Test
    public void testCreateUnknownTransportThrowsExceptionWithAvailableTypes() {
        TransportConfig config = new TransportConfig();
        config.setType("grpc");

        try {
            TransportRegistry.create(config);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            String message = e.getMessage();
            assertNotNull(message);
            assertTrue("message should mention unknown type: " + message,
                    message.toLowerCase().contains("grpc"));
            assertTrue("message should list available types: " + message,
                    message.contains("sse") && message.contains("stdio")
                            && message.contains("streamable-http")
                            && message.contains("websocket"));
        }
    }

    @Test
    public void testCreateWithNullConfigThrowsException() {
        try {
            TransportRegistry.create(null);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertNotNull(e.getMessage());
        }
    }
}
