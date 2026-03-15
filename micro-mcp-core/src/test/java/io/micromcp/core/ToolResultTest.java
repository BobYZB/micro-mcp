package io.micromcp.core;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class ToolResultTest {

    @Test
    public void testSuccessResult() {
        ContentItem item = new ContentItem();
        item.setType("text");
        item.setText("hello");

        ToolResult result = new ToolResult();
        result.setContent(Arrays.asList(item));
        result.setError(false);

        assertFalse(result.isError());
        assertEquals(1, result.getContent().size());
        assertEquals("hello", result.getContent().get(0).getText());
    }

    @Test
    public void testErrorResult() {
        ContentItem item = new ContentItem();
        item.setType("text");
        item.setText("Not found");

        ToolResult result = new ToolResult();
        result.setContent(Arrays.asList(item));
        result.setError(true);

        assertTrue(result.isError());
    }
}
