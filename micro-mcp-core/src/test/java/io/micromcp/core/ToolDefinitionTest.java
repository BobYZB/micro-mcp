package io.micromcp.core;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;

public class ToolDefinitionTest {

    @Test
    public void testNameAndDescription() {
        ToolDefinition tool = new ToolDefinition();
        tool.setName("users_list");
        tool.setDescription("列出所有用户");
        assertEquals("users_list", tool.getName());
        assertEquals("列出所有用户", tool.getDescription());
    }

    @Test
    public void testInvokerIsNullByDefault() {
        ToolDefinition tool = new ToolDefinition();
        assertNull(tool.getInvoker());
    }

    @Test
    public void testInputSchemaAssignment() {
        ToolDefinition tool = new ToolDefinition();
        JsonSchema schema = new JsonSchema();
        schema.setType("object");
        tool.setInputSchema(schema);
        assertSame(schema, tool.getInputSchema());
    }

    @Test
    public void testTagsReturnEmptyListWhenNull() {
        ToolDefinition tool = new ToolDefinition();
        assertNotNull(tool.getTags());
        assertTrue(tool.getTags().isEmpty());
    }

    @Test
    public void testTagsImmutable() {
        ToolDefinition tool = new ToolDefinition();
        tool.setTags(Arrays.asList("user", "admin"));
        try {
            tool.getTags().add("extra");
            fail("Should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException e) {
            // expected
        }
    }

    @Test
    public void testTagsDefensiveCopy() {
        java.util.List<String> original = new java.util.ArrayList<>(Arrays.asList("a", "b"));
        ToolDefinition tool = new ToolDefinition();
        tool.setTags(original);
        original.add("c");
        assertEquals(2, tool.getTags().size());
    }

    @Test
    public void testSetTagsNull() {
        ToolDefinition tool = new ToolDefinition();
        tool.setTags(null);
        assertTrue(tool.getTags().isEmpty());
    }

    @Test
    public void testInvokerFunctionalInterface() throws Exception {
        ToolDefinition tool = new ToolDefinition();
        ToolResult expected = new ToolResult();
        tool.setInvoker(args -> expected);
        assertSame(expected, tool.getInvoker().invoke(Collections.emptyMap()));
    }

    @Test
    public void testInvokerReceivesArguments() throws Exception {
        ToolDefinition tool = new ToolDefinition();
        final Map[] captured = new Map[1];
        tool.setInvoker(args -> {
            captured[0] = args;
            return new ToolResult();
        });
        Map<String, Object> args = new HashMap<>();
        args.put("id", "42");
        tool.getInvoker().invoke(args);
        assertEquals("42", captured[0].get("id"));
    }
}
