package io.micromcp.core;

import org.junit.Test;
import static org.junit.Assert.*;

public class ResourceDefinitionTest {

    @Test
    public void testAllFields() {
        ResourceDefinition res = new ResourceDefinition();
        res.setUri("file://data.json");
        res.setName("data");
        res.setDescription("数据文件");
        res.setMimeType("application/json");

        assertEquals("file://data.json", res.getUri());
        assertEquals("data", res.getName());
        assertEquals("数据文件", res.getDescription());
        assertEquals("application/json", res.getMimeType());
    }

    @Test
    public void testReaderFunctionalInterface() throws Exception {
        ResourceDefinition res = new ResourceDefinition();
        ResourceContent expected = new ResourceContent();
        expected.setUri("file://data.json");
        expected.setText("content");
        res.setReader(uri -> expected);

        ResourceContent result = res.getReader().read("file://data.json");
        assertSame(expected, result);
    }

    @Test
    public void testReaderIsNullByDefault() {
        ResourceDefinition res = new ResourceDefinition();
        assertNull(res.getReader());
    }
}
