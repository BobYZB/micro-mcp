package io.micromcp.adapter;

import io.micromcp.adapter.rest.RestProtocolAdapter;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Tests for {@link AdapterRegistry} SPI lookup.
 */
public class AdapterRegistryTest {

    @Test
    public void testAvailableProtocolsIncludesRest() {
        List<String> protocols = AdapterRegistry.availableProtocols();

        assertEquals(1, protocols.size());
        assertEquals("rest", protocols.get(0));
    }

    @Test
    public void testCreateRestAdapter() {
        AdapterConfig config = new AdapterConfig();
        config.setProtocol("rest");
        config.setBaseUrl("http://localhost:8080");

        ProtocolAdapter adapter = AdapterRegistry.create("rest", config);

        assertNotNull(adapter);
        assertTrue(adapter instanceof RestProtocolAdapter);
        assertEquals("rest", adapter.getProtocol());
    }

    @Test
    public void testCreateIsCaseInsensitive() {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        ProtocolAdapter adapter = AdapterRegistry.create("REST", config);

        assertTrue(adapter instanceof RestProtocolAdapter);
    }

    @Test
    public void testCreateUnknownProtocolThrowsExceptionWithAvailableProtocols() {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        try {
            AdapterRegistry.create("grpc", config);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            String message = e.getMessage();
            assertNotNull(message);
            assertTrue("message should mention unknown protocol: " + message,
                    message.toLowerCase().contains("grpc"));
            assertTrue("message should list available protocols: " + message,
                    message.contains("rest"));
        }
    }

    @Test
    public void testCreateWithNullProtocolThrowsException() {
        AdapterConfig config = new AdapterConfig();
        try {
            AdapterRegistry.create(null, config);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertNotNull(e.getMessage());
        }
    }

    @Test
    public void testCreateWithNullConfigThrowsException() {
        try {
            AdapterRegistry.create("rest", null);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertNotNull(e.getMessage());
        }
    }
}
