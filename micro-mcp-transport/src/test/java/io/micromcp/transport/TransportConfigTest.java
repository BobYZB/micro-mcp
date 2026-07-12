package io.micromcp.transport;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/**
 * Tests for TransportConfig — configuration for the transport layer.
 */
public class TransportConfigTest {

    @Test
    public void testDefaultValues() {
        TransportConfig config = new TransportConfig();

        // Defaults bind to localhost for safe local development.
        assertEquals("sse", config.getType());
        assertEquals(8080, config.getPort());
        assertEquals("/mcp", config.getBasePath());
        assertEquals("127.0.0.1", config.getHost());
        assertNotNull(config.getSecurity());
    }

    @Test
    public void testSetType() {
        TransportConfig config = new TransportConfig();
        config.setType("stdio");

        assertEquals("stdio", config.getType());
    }

    @Test
    public void testSetPort() {
        TransportConfig config = new TransportConfig();
        config.setPort(9090);

        assertEquals(9090, config.getPort());
    }

    @Test
    public void testSetBasePath() {
        TransportConfig config = new TransportConfig();
        config.setBasePath("/api/mcp");

        assertEquals("/api/mcp", config.getBasePath());
    }

    @Test
    public void testSetHost() {
        TransportConfig config = new TransportConfig();
        config.setHost("127.0.0.1");

        assertEquals("127.0.0.1", config.getHost());
    }
}
