package io.micromcp.adapter.rest;

import io.micromcp.adapter.AdapterConfig;
import io.micromcp.core.ToolDefinition;
import io.micromcp.core.annotation.McpExpose;
import io.micromcp.core.annotation.McpTool;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for RestProtocolAdapter — top-level adapter that orchestrates
 * annotation discovery and tool registration.
 */
public class RestProtocolAdapterTest {

    @McpExpose
    static class SampleController {
        @McpTool(name = "health_check", description = "Health check endpoint")
        public Object health() {
            return null;
        }
    }

    // --- Lifecycle ---

    @Test
    public void testIsNotRunningBeforeStart() {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");
        RestProtocolAdapter adapter = new RestProtocolAdapter(config);

        assertFalse(adapter.isRunning());
    }

    @Test
    public void testIsRunningAfterStart() throws Exception {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");
        RestProtocolAdapter adapter = new RestProtocolAdapter(config);
        adapter.start();

        assertTrue(adapter.isRunning());

        adapter.stop();
    }

    @Test
    public void testIsNotRunningAfterStop() throws Exception {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");
        RestProtocolAdapter adapter = new RestProtocolAdapter(config);
        adapter.start();
        adapter.stop();

        assertFalse(adapter.isRunning());
    }

    @Test
    public void testGetProtocolReturnsRest() {
        AdapterConfig config = new AdapterConfig();
        RestProtocolAdapter adapter = new RestProtocolAdapter(config);

        assertEquals("rest", adapter.getProtocol());
    }

    // --- discoverTools ---

    @Test
    public void testDiscoverToolsFromAnnotatedClasses() throws Exception {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");
        RestProtocolAdapter adapter = new RestProtocolAdapter(config);

        List<ToolDefinition> tools = adapter.discoverTools(
                java.util.Collections.<Class<?>>singletonList(SampleController.class));

        assertFalse(tools.isEmpty());
        assertNotNull(tools.get(0).getName());
        assertNotNull(tools.get(0).getInvoker());
    }

    @Test
    public void testDiscoverToolsReturnsEmptyForEmptyInput() throws Exception {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");
        RestProtocolAdapter adapter = new RestProtocolAdapter(config);

        List<ToolDefinition> tools = adapter.discoverTools(
                java.util.Collections.<Class<?>>emptyList());

        assertTrue(tools.isEmpty());
    }
}
