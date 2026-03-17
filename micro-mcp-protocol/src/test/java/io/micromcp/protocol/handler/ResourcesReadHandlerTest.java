package io.micromcp.protocol.handler;

import io.micromcp.core.*;
import io.micromcp.protocol.JsonRpcError;
import io.micromcp.protocol.JsonRpcException;
import io.micromcp.server.DefaultMcpRegistry;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class ResourcesReadHandlerTest {

    private ResourceDefinition textResource(String uri, String text) {
        ResourceDefinition r = new ResourceDefinition();
        r.setUri(uri);
        r.setMimeType("text/plain");
        r.setReader(u -> {
            ResourceContent c = new ResourceContent();
            c.setUri(u);
            c.setMimeType("text/plain");
            c.setText(text);
            return c;
        });
        return r;
    }

    @Test
    public void testReadExistingResource() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        reg.registerResource(textResource("file://hello.txt", "Hello World"));

        ResourcesReadHandler handler = new ResourcesReadHandler(reg);
        Map<String, Object> params = new HashMap<>();
        params.put("uri", "file://hello.txt");

        Map result = (Map) handler.handle(params);
        List contents = (List) result.get("contents");
        assertEquals(1, contents.size());
        assertEquals("Hello World", ((Map) contents.get(0)).get("text"));
    }

    @Test
    public void testMissingUriThrows() {
        ResourcesReadHandler handler = new ResourcesReadHandler(new DefaultMcpRegistry());
        try {
            handler.handle(new HashMap<>());
            fail("Should throw JsonRpcException");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_PARAMS, e.getCode());
        }
    }

    @Test
    public void testNonExistentResourceThrows() {
        ResourcesReadHandler handler = new ResourcesReadHandler(new DefaultMcpRegistry());
        Map<String, Object> params = new HashMap<>();
        params.put("uri", "file://missing.txt");
        try {
            handler.handle(params);
            fail("Should throw JsonRpcException");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_PARAMS, e.getCode());
            assertTrue(e.getMessage().contains("missing.txt"));
        }
    }

    @Test
    public void testReaderThrowsResourceReadException() {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        ResourceDefinition r = new ResourceDefinition();
        r.setUri("file://bad.txt");
        r.setReader(uri -> { throw new ResourceReadException("read failed"); });
        reg.registerResource(r);

        ResourcesReadHandler handler = new ResourcesReadHandler(reg);
        Map<String, Object> params = new HashMap<>();
        params.put("uri", "file://bad.txt");
        try {
            handler.handle(params);
            fail("Should throw JsonRpcException");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INTERNAL_ERROR, e.getCode());
        }
    }

    @Test
    public void testBlobContentReturned() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        ResourceDefinition r = new ResourceDefinition();
        r.setUri("file://img.png");
        r.setReader(uri -> {
            ResourceContent c = new ResourceContent();
            c.setUri(uri);
            c.setMimeType("image/png");
            c.setBlob("base64data");
            return c;
        });
        reg.registerResource(r);

        ResourcesReadHandler handler = new ResourcesReadHandler(reg);
        Map<String, Object> params = new HashMap<>();
        params.put("uri", "file://img.png");

        Map result = (Map) handler.handle(params);
        List contents = (List) result.get("contents");
        assertEquals("base64data", ((Map) contents.get(0)).get("blob"));
    }
}
