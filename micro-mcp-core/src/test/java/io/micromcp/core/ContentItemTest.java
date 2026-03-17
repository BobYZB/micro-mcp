package io.micromcp.core;

import org.junit.Test;
import static org.junit.Assert.*;

public class ContentItemTest {

    @Test
    public void testTextContent() {
        ContentItem item = new ContentItem();
        item.setType("text");
        item.setText("Hello World");
        assertEquals("text", item.getType());
        assertEquals("Hello World", item.getText());
        assertNull(item.getMimeType());
        assertNull(item.getData());
        assertNull(item.getUri());
    }

    @Test
    public void testImageContent() {
        ContentItem item = new ContentItem();
        item.setType("image");
        item.setMimeType("image/png");
        item.setData("base64encodeddata");
        assertEquals("image", item.getType());
        assertEquals("image/png", item.getMimeType());
        assertEquals("base64encodeddata", item.getData());
    }

    @Test
    public void testResourceContent() {
        ContentItem item = new ContentItem();
        item.setType("resource");
        item.setUri("file://data.json");
        item.setMimeType("application/json");
        assertEquals("resource", item.getType());
        assertEquals("file://data.json", item.getUri());
        assertEquals("application/json", item.getMimeType());
    }

    @Test
    public void testAllFieldsNullByDefault() {
        ContentItem item = new ContentItem();
        assertNull(item.getType());
        assertNull(item.getText());
        assertNull(item.getMimeType());
        assertNull(item.getData());
        assertNull(item.getUri());
    }
}
