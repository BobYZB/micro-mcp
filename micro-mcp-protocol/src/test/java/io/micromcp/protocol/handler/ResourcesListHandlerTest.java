package io.micromcp.protocol.handler;

import io.micromcp.core.*;
import io.micromcp.server.DefaultMcpRegistry;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class ResourcesListHandlerTest {

    private ResourceDefinition resource(String uri, String name, String mimeType) {
        ResourceDefinition r = new ResourceDefinition();
        r.setUri(uri);
        r.setName(name);
        r.setMimeType(mimeType);
        return r;
    }

    @Test
    public void testEmptyRegistry() throws Exception {
        ResourcesListHandler handler = new ResourcesListHandler(new DefaultMcpRegistry());
        Map result = (Map) handler.handle(new HashMap<>());
        List resources = (List) result.get("resources");
        assertNotNull(resources);
        assertTrue(resources.isEmpty());
    }

    @Test
    public void testListsRegisteredResources() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        reg.registerResource(resource("file://a.txt", "a", "text/plain"));
        reg.registerResource(resource("file://b.json", "b", "application/json"));

        ResourcesListHandler handler = new ResourcesListHandler(reg);
        Map result = (Map) handler.handle(new HashMap<>());
        List resources = (List) result.get("resources");
        assertEquals(2, resources.size());
    }

    @Test
    public void testResourceEntryFields() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        reg.registerResource(resource("file://data.txt", "data", "text/plain"));

        ResourcesListHandler handler = new ResourcesListHandler(reg);
        Map result = (Map) handler.handle(new HashMap<>());
        List resources = (List) result.get("resources");
        Map entry = (Map) resources.get(0);

        assertEquals("file://data.txt", entry.get("uri"));
        assertEquals("data", entry.get("name"));
        assertEquals("text/plain", entry.get("mimeType"));
    }
}
