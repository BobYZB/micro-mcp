package io.micromcp.config;

import org.junit.Test;
import static org.junit.Assert.*;

public class McpConfigLoaderTest {

    @Test
    public void testLoadFromClasspathReturnsDefault() {
        McpConfigLoader loader = new McpConfigLoader();
        McpServerConfig config = loader.loadFromClasspath();

        assertNotNull(config);
        assertNotNull(config.getTransport());
        assertEquals("sse", config.getTransport().getType());
        assertEquals(8080, config.getTransport().getPort());
        assertEquals("/mcp", config.getTransport().getBasePath());
        assertEquals("0.0.0.0", config.getTransport().getHost());

        assertNotNull(config.getScanner());
        assertTrue(config.getScanner().isRecursive());

        assertNotNull(config.getSecurity());
        assertFalse(config.getSecurity().isEnabled());
    }

    @Test
    public void testDefaultValues() {
        TransportConfig transport = new TransportConfig();
        assertEquals("sse", transport.getType());
        assertEquals(8080, transport.getPort());

        ScannerConfig scanner = new ScannerConfig();
        assertTrue(scanner.isRecursive());

        SecurityConfig security = new SecurityConfig();
        assertFalse(security.isEnabled());
    }
}
