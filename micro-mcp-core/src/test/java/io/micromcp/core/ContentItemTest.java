package io.micromcp.core;

import org.junit.Test;
import static org.junit.Assert.*;

public class ContentItemTest {

    @Test
    public void testTextContent() {
        ContentItem item = new ContentItem();
        item.setType("text");
        item.setText("hello world");

        assertEquals("text", item.getType());
        assertEquals("hello world", item.getText());
    }

    @Test
    public void testImageContent() {
        ContentItem item = new ContentItem();
        item.setType("image");
        item.setMimeType("image/png");
        item.setData("base64data");

        assertEquals("image", item.getType());
        assertEquals("image/png", item.getMimeType());
        assertEquals("base64data", item.getData());
    }

    @Test
    public void testResourceContent() {
        ContentItem item = new ContentItem();
        item.setType("resource");
        item.setUri("file:///config.json");

        assertEquals("resource", item.getType());
        assertEquals("file:///config.json", item.getUri());
    }
}
