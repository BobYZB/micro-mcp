package io.micromcp.core;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for JsonSchema domain model.
 */
public class JsonSchemaTest {

    // --- Happy path ---

    @Test
    public void testStringSchema() {
        JsonSchema schema = JsonSchema.string("A string value");
        assertEquals("string", schema.getType());
        assertEquals("A string value", schema.getDescription());
        assertTrue(schema.getProperties().isEmpty());
        assertTrue(schema.getRequired().isEmpty());
    }

    @Test
    public void testNumberSchema() {
        JsonSchema schema = JsonSchema.number("A numeric value");
        assertEquals("number", schema.getType());
    }

    @Test
    public void testIntegerSchema() {
        JsonSchema schema = JsonSchema.integer("An integer value");
        assertEquals("integer", schema.getType());
    }

    @Test
    public void testBooleanSchema() {
        JsonSchema schema = JsonSchema.bool("A boolean value");
        assertEquals("boolean", schema.getType());
    }

    @Test
    public void testObjectSchemaWithProperties() {
        JsonSchema schema = JsonSchema.object()
                .property("id", JsonSchema.string("User ID"))
                .property("age", JsonSchema.number("User age"))
                .required("id")
                .build();

        assertEquals("object", schema.getType());
        assertEquals(2, schema.getProperties().size());
        assertNotNull(schema.getProperties().get("id"));
        assertEquals("string", schema.getProperties().get("id").getType());
        assertTrue(schema.getRequired().contains("id"));
        assertFalse(schema.getRequired().contains("age"));
    }

    @Test
    public void testObjectSchemaWithNoProperties() {
        JsonSchema schema = JsonSchema.object().build();
        assertEquals("object", schema.getType());
        assertTrue(schema.getProperties().isEmpty());
        assertTrue(schema.getRequired().isEmpty());
    }

    @Test
    public void testArraySchema() {
        JsonSchema schema = JsonSchema.array(JsonSchema.string("item"), "A list of strings");
        assertEquals("array", schema.getType());
        assertNotNull(schema.getItems());
        assertEquals("string", schema.getItems().getType());
    }

    @Test
    public void testEnumSchema() {
        JsonSchema schema = JsonSchema.enumOf(Arrays.asList("ASC", "DESC"), "Sort order");
        assertEquals("string", schema.getType());
        assertNotNull(schema.getEnumValues());
        assertTrue(schema.getEnumValues().contains("ASC"));
        assertTrue(schema.getEnumValues().contains("DESC"));
    }

    @Test
    public void testSchemaWithDefaultValue() {
        JsonSchema schema = JsonSchema.string("Status").withDefaultValue("new");

        assertEquals("new", schema.getDefaultValue());
        assertEquals("string", schema.getType());
    }

    // --- Edge cases ---

    @Test
    public void testObjectWithMultipleRequired() {
        JsonSchema schema = JsonSchema.object()
                .property("a", JsonSchema.string("A"))
                .property("b", JsonSchema.string("B"))
                .property("c", JsonSchema.string("C"))
                .required("a")
                .required("b")
                .build();

        assertEquals(2, schema.getRequired().size());
        assertTrue(schema.getRequired().contains("a"));
        assertTrue(schema.getRequired().contains("b"));
        assertFalse(schema.getRequired().contains("c"));
    }

    @Test
    public void testNestedObjectSchema() {
        JsonSchema inner = JsonSchema.object()
                .property("street", JsonSchema.string("Street"))
                .build();

        JsonSchema outer = JsonSchema.object()
                .property("address", inner)
                .build();

        assertNotNull(outer.getProperties().get("address"));
        assertEquals("object", outer.getProperties().get("address").getType());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testEnumValuesCannotBeNull() {
        JsonSchema.enumOf(null, "desc");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testEnumValuesCannotBeEmpty() {
        JsonSchema.enumOf(Arrays.asList(), "desc");
    }
}
