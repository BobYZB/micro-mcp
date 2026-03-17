package io.micromcp.core;

import org.junit.Test;
import static org.junit.Assert.*;

public class ResourceContentTest {

    @Test
    public void testTextContent() {
        ResourceContent content = new ResourceContent();
        content.setUri("file://readme.txt");
        content.setMimeType("text/plain");
        content.setText("Hello");

        assertEquals("file://readme.txt", content.getUri());
        assertEquals("text/plain", content.getMimeType());
        assertEquals("Hello", content.getText());
        assertNull(content.getBlob());
    }

    @Test
    public void testBlobContent() {
        ResourceContent content = new ResourceContent();
        content.setUri("file://image.png");
        content.setMimeType("image/png");
        content.setBlob("base64data");

        assertEquals("base64data", content.getBlob());
        assertNull(content.getText());
    }

    @Test
    public void testAllFieldsNullByDefault() {
        ResourceContent content = new ResourceContent();
        assertNull(content.getUri());
        assertNull(content.getMimeType());
        assertNull(content.getText());
        assertNull(content.getBlob());
    }
}
