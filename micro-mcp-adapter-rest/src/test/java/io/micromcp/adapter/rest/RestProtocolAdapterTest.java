package io.micromcp.adapter.rest;

import io.micromcp.core.ContentItem;
import io.micromcp.core.ToolResult;
import io.micromcp.adapter.RestEndpointDescriptor;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;

public class RestProtocolAdapterTest {

    @Test
    public void testInvokeUnknownToolReturnsError() {
        io.micromcp.config.AdapterConfig config = new io.micromcp.config.AdapterConfig();
        config.setBaseUrl("http://localhost:8080");
        config.setConnectTimeout(1000);
        config.setReadTimeout(1000);
        config.setScanPackages(new java.util.ArrayList<>());

        RestProtocolAdapter adapter = new RestProtocolAdapter(config);

        ToolResult result = adapter.invokeTool("nonexistent_tool", new HashMap<>());

        assertTrue(result.isError());
        assertEquals(1, result.getContent().size());
        assertTrue(result.getContent().get(0).getText().contains("nonexistent_tool"));
    }

    @Test
    public void testIsRunningAlwaysTrue() {
        io.micromcp.config.AdapterConfig config = new io.micromcp.config.AdapterConfig();
        config.setBaseUrl("http://localhost:8080");
        config.setConnectTimeout(1000);
        config.setReadTimeout(1000);
        config.setScanPackages(new java.util.ArrayList<>());

        RestProtocolAdapter adapter = new RestProtocolAdapter(config);
        assertTrue(adapter.isRunning());
    }

    @Test
    public void testGetProtocol() {
        io.micromcp.config.AdapterConfig config = new io.micromcp.config.AdapterConfig();
        config.setBaseUrl("http://localhost:8080");
        config.setConnectTimeout(1000);
        config.setReadTimeout(1000);
        config.setScanPackages(new java.util.ArrayList<>());

        RestProtocolAdapter adapter = new RestProtocolAdapter(config);
        assertEquals("rest", adapter.getProtocol());
    }
}
