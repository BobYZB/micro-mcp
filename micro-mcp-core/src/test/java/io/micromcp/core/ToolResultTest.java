package io.micromcp.core;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for ToolResult and ContentItem domain models.
 */
public class ToolResultTest {

    // --- Happy path ---

    @Test
    public void testTextResult() {
        ToolResult result = ToolResult.text("Hello, world!");

        assertNotNull(result.getContent());
        assertEquals(1, result.getContent().size());
        assertEquals("text", result.getContent().get(0).getType());
        assertEquals("Hello, world!", result.getContent().get(0).getText());
        assertFalse(result.isError());
    }

    @Test
    public void testErrorResult() {
        ToolResult result = ToolResult.error("Something went wrong");

        assertTrue(result.isError());
        assertEquals(1, result.getContent().size());
        assertEquals("text", result.getContent().get(0).getType());
        assertEquals("Something went wrong", result.getContent().get(0).getText());
    }

    @Test
    public void testMultipleContentItems() {
        ToolResult result = ToolResult.of(
                Arrays.asList(
                        ContentItem.text("First"),
                        ContentItem.text("Second")
                ),
                false
        );

        assertEquals(2, result.getContent().size());
        assertEquals("First", result.getContent().get(0).getText());
        assertEquals("Second", result.getContent().get(1).getText());
        assertFalse(result.isError());
    }

    @Test
    public void testImageContentItem() {
        ContentItem item = ContentItem.image("image/png", "base64data==");

        assertEquals("image", item.getType());
        assertEquals("image/png", item.getMimeType());
        assertEquals("base64data==", item.getData());
    }

    @Test
    public void testTextContentItemCanCarryMimeType() {
        ContentItem item = ContentItem.text("{\"ok\":true}", "application/json");

        assertEquals("text", item.getType());
        assertEquals("{\"ok\":true}", item.getText());
        assertEquals("application/json", item.getMimeType());
    }

    @Test
    public void testStructuredToolResult() {
        Map<String, Object> structured = new LinkedHashMap<String, Object>();
        structured.put("statusCode", 200);
        structured.put("body", Collections.singletonMap("ok", Boolean.TRUE));

        ToolResult result = ToolResult.of(
                Collections.singletonList(ContentItem.text("{\"ok\":true}", "application/json")),
                false,
                structured);

        assertEquals(200, result.getStructuredContent().get("statusCode"));
        assertFalse(result.isError());
    }

    @Test
    public void testResourceContentItem() {
        ContentItem item = ContentItem.resource("file:///data.json");

        assertEquals("resource", item.getType());
        assertEquals("file:///data.json", item.getUri());
    }

    // --- Edge cases ---

    @Test(expected = IllegalArgumentException.class)
    public void testContentCannotBeNull() {
        ToolResult.of(null, false);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testTextContentCannotBeNull() {
        ContentItem.text(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testImageMimeTypeCannotBeNull() {
        ContentItem.image(null, "data");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testResourceUriCannotBeNull() {
        ContentItem.resource(null);
    }
}
