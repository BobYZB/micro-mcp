package io.micromcp.core;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * Tests for ResourceReader, ResourceContent and ResourceReadException.
 */
public class ResourceReaderTest {

    // --- Happy path ---

    @Test
    public void testReadTextResource() throws ResourceReadException {
        ResourceReader reader = uri -> ResourceContent.text(uri, "file content");

        ResourceContent content = reader.read("file:///config.txt");

        assertNotNull(content);
        assertEquals("file:///config.txt", content.getUri());
        assertEquals("file content", content.getText());
        assertNull(content.getBlob());
    }

    @Test
    public void testReadBlobResource() throws ResourceReadException {
        ResourceReader reader = uri -> ResourceContent.blob(uri, "application/octet-stream", "base64==");

        ResourceContent content = reader.read("file:///image.png");

        assertEquals("file:///image.png", content.getUri());
        assertEquals("application/octet-stream", content.getMimeType());
        assertEquals("base64==", content.getBlob());
        assertNull(content.getText());
    }

    @Test
    public void testResourceContentTextWithMimeType() throws ResourceReadException {
        ResourceContent content = ResourceContent.text("file:///x.json", "application/json", "{}");
        assertEquals("application/json", content.getMimeType());
        assertEquals("{}", content.getText());
    }

    // --- Error handling ---

    @Test(expected = ResourceReadException.class)
    public void testReaderCanThrowResourceReadException() throws ResourceReadException {
        ResourceReader reader = uri -> {
            throw new ResourceReadException("File not found: " + uri);
        };
        reader.read("file:///missing.txt");
    }

    @Test
    public void testResourceReadExceptionMessage() {
        ResourceReadException ex = new ResourceReadException("Not found");
        assertEquals("Not found", ex.getMessage());
    }

    @Test
    public void testResourceReadExceptionWithCause() {
        RuntimeException cause = new RuntimeException("IO error");
        ResourceReadException ex = new ResourceReadException("Read failed", cause);
        assertEquals(cause, ex.getCause());
    }

    // --- Edge cases ---

    @Test(expected = IllegalArgumentException.class)
    public void testTextContentUriCannotBeNull() {
        ResourceContent.text(null, "content");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testBlobContentUriCannotBeNull() {
        ResourceContent.blob(null, "application/octet-stream", "data");
    }
}
