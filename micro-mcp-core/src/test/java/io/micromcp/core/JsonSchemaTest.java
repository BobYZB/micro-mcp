package io.micromcp.core;

import org.junit.Test;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;

public class JsonSchemaTest {

    @Test
    public void testTypeField() {
        JsonSchema schema = new JsonSchema();
        schema.setType("object");
        assertEquals("object", schema.getType());
    }

    @Test
    public void testDescriptionField() {
        JsonSchema schema = new JsonSchema();
        schema.setDescription("用户对象");
        assertEquals("用户对象", schema.getDescription());
    }

    @Test
    public void testRequiredFields() {
        JsonSchema schema = new JsonSchema();
        schema.setRequired(Arrays.asList("name", "email"));
        assertEquals(2, schema.getRequired().size());
        assertTrue(schema.getRequired().contains("name"));
        assertTrue(schema.getRequired().contains("email"));
    }

    @Test
    public void testRequiredImmutable() {
        JsonSchema schema = new JsonSchema();
        schema.setRequired(Arrays.asList("name"));
        try {
            schema.getRequired().add("age");
            fail("Should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException e) {
            // expected
        }
    }

    @Test
    public void testRequiredDefensiveCopy() {
        java.util.List<String> original = new java.util.ArrayList<>(Arrays.asList("name"));
        JsonSchema schema = new JsonSchema();
        schema.setRequired(original);
        original.add("email");
        assertEquals(1, schema.getRequired().size());
    }

    @Test
    public void testRequiredEmptyWhenNull() {
        JsonSchema schema = new JsonSchema();
        assertNotNull(schema.getRequired());
        assertTrue(schema.getRequired().isEmpty());
    }

    @Test
    public void testSetRequiredNull() {
        JsonSchema schema = new JsonSchema();
        schema.setRequired(null);
        assertTrue(schema.getRequired().isEmpty());
    }

    @Test
    public void testNestedSchemaViaToolDefinition() {
        // 验证 JsonSchema 可作为 inputSchema 嵌套在 ToolDefinition 中
        JsonSchema inner = new JsonSchema();
        inner.setType("string");
        inner.setDescription("用户名");

        JsonSchema outer = new JsonSchema();
        outer.setType("object");
        outer.setDescription("请求体");
        outer.setRequired(Arrays.asList("username"));

        ToolDefinition tool = new ToolDefinition();
        tool.setInputSchema(outer);

        assertEquals("object", tool.getInputSchema().getType());
        assertEquals(1, tool.getInputSchema().getRequired().size());
    }

    @Test
    public void testAllFieldsNull() {
        JsonSchema schema = new JsonSchema();
        assertNull(schema.getType());
        assertNull(schema.getDescription());
        assertTrue(schema.getRequired().isEmpty());
    }
}
