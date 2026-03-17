package io.micromcp.core;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;

public class ToolResultTest {

    @Test
    public void testSuccessResult() {
        ToolResult result = new ToolResult();
        result.setError(false);
        assertFalse(result.isError());
    }

    @Test
    public void testErrorResult() {
        ToolResult result = new ToolResult();
        result.setError(true);
        assertTrue(result.isError());
    }

    @Test
    public void testContentItems() {
        ContentItem item = new ContentItem();
        item.setType("text");
        item.setText("hello");

        ToolResult result = new ToolResult();
        result.setContent(Collections.singletonList(item));

        assertEquals(1, result.getContent().size());
        assertEquals("text", result.getContent().get(0).getType());
        assertEquals("hello", result.getContent().get(0).getText());
    }

    @Test
    public void testContentImmutable() {
        ContentItem item = new ContentItem();
        item.setType("text");
        ToolResult result = new ToolResult();
        result.setContent(Collections.singletonList(item));
        try {
            result.getContent().add(new ContentItem());
            fail("Should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException e) {
            // expected
        }
    }

    @Test
    public void testContentDefensiveCopy() {
        java.util.List<ContentItem> original = new java.util.ArrayList<>();
        original.add(new ContentItem());
        ToolResult result = new ToolResult();
        result.setContent(original);
        original.add(new ContentItem());
        assertEquals(1, result.getContent().size());
    }

    @Test
    public void testContentEmptyWhenNull() {
        ToolResult result = new ToolResult();
        assertNotNull(result.getContent());
        assertTrue(result.getContent().isEmpty());
    }

    @Test
    public void testSetContentNull() {
        ToolResult result = new ToolResult();
        result.setContent(null);
        assertTrue(result.getContent().isEmpty());
    }

    @Test
    public void testMultipleContentItems() {
        ContentItem text = new ContentItem();
        text.setType("text");
        text.setText("result text");

        ContentItem image = new ContentItem();
        image.setType("image");
        image.setMimeType("image/png");
        image.setData("base64data");

        ToolResult result = new ToolResult();
        result.setContent(Arrays.asList(text, image));
        result.setError(false);

        assertEquals(2, result.getContent().size());
        assertFalse(result.isError());
    }
}
