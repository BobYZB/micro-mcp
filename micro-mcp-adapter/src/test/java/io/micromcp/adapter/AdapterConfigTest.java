package io.micromcp.adapter;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for AdapterConfig — REST adapter configuration.
 */
public class AdapterConfigTest {

    @Test
    public void testDefaultValues() {
        AdapterConfig config = new AdapterConfig();

        assertEquals("rest", config.getProtocol());
        assertNull(config.getBaseUrl());
        assertTrue(config.getScanPackages().isEmpty());
        assertTrue(config.getDefaultHeaders().isEmpty());
        assertEquals(5000, config.getConnectTimeout());
        assertEquals(30000, config.getReadTimeout());
    }

    @Test
    public void testSetBaseUrl() {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        assertEquals("http://localhost:8080", config.getBaseUrl());
    }

    @Test
    public void testSetScanPackages() {
        AdapterConfig config = new AdapterConfig();
        config.setScanPackages(Arrays.asList("com.example.api", "com.example.service"));

        assertEquals(2, config.getScanPackages().size());
        assertEquals("com.example.api", config.getScanPackages().get(0));
    }

    @Test
    public void testSetDefaultHeaders() {
        AdapterConfig config = new AdapterConfig();
        Map<String, String> headers = new HashMap<String, String>();
        headers.put("Authorization", "Bearer token123");
        config.setDefaultHeaders(headers);

        assertEquals("Bearer token123", config.getDefaultHeaders().get("Authorization"));
    }

    @Test
    public void testSetTimeouts() {
        AdapterConfig config = new AdapterConfig();
        config.setConnectTimeout(3000);
        config.setReadTimeout(10000);

        assertEquals(3000, config.getConnectTimeout());
        assertEquals(10000, config.getReadTimeout());
    }

    @Test
    public void testSetProtocol() {
        AdapterConfig config = new AdapterConfig();
        config.setProtocol("grpc");

        assertEquals("grpc", config.getProtocol());
    }
}
