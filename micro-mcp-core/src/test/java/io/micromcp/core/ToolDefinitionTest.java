package io.micromcp.core;

import org.junit.Test;
import static org.junit.Assert.*;

public class ToolDefinitionTest {

    @Test
    public void testToolDefinitionConstruction() {
        ToolDefinition tool = new ToolDefinition();
        tool.setName("users_list");
        tool.setDescription("列出所有用户");

        assertEquals("users_list", tool.getName());
        assertEquals("列出所有用户", tool.getDescription());
        assertNull(tool.getInvoker());
    }

    @Test
    public void testTagsImmutable() {
        ToolDefinition tool = new ToolDefinition();
        java.util.List<String> tags = new java.util.ArrayList<String>();
        tags.add("user");
        tool.setTags(tags);

        java.util.List<String> retrieved = tool.getTags();
        assertEquals(1, retrieved.size());

        try {
            retrieved.add("test");
            fail("Should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException e) {
            // Expected
        }
    }
}
