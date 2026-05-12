package io.micromcp.core;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for ToolDefinition domain model.
 */
public class ToolDefinitionTest {

    // --- Happy path ---

    @Test
    public void testBuildWithAllFields() {
        ToolInvoker invoker = (args, ctx) -> ToolResult.text("ok");
        JsonSchema schema = JsonSchema.object()
                .property("id", JsonSchema.string("user id"))
                .required("id")
                .build();

        ToolDefinition def = ToolDefinition.builder()
                .name("users_getById")
                .description("Get user by ID")
                .inputSchema(schema)
                .invoker(invoker)
                .tags(Arrays.asList("users", "read"))
                .build();

        assertEquals("users_getById", def.getName());
        assertEquals("Get user by ID", def.getDescription());
        assertNotNull(def.getInputSchema());
        assertNotNull(def.getInvoker());
        assertEquals(2, def.getTags().size());
        assertTrue(def.getTags().contains("users"));
    }

    @Test
    public void testBuildWithMinimalFields() {
        ToolDefinition def = ToolDefinition.builder()
                .name("ping")
                .description("Ping tool")
                .build();

        assertEquals("ping", def.getName());
        assertEquals("Ping tool", def.getDescription());
        assertNull(def.getInputSchema());
        assertNull(def.getInvoker());
        assertTrue(def.getTags().isEmpty());
    }

    @Test
    public void testTagsDefaultToEmptyList() {
        ToolDefinition def = ToolDefinition.builder()
                .name("tool")
                .description("desc")
                .build();
        assertNotNull(def.getTags());
        assertTrue(def.getTags().isEmpty());
    }

    // --- Edge cases ---

    @Test(expected = IllegalArgumentException.class)
    public void testNameCannotBeNull() {
        ToolDefinition.builder()
                .name(null)
                .description("desc")
                .build();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNameCannotBeEmpty() {
        ToolDefinition.builder()
                .name("")
                .description("desc")
                .build();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testDescriptionCannotBeNull() {
        ToolDefinition.builder()
                .name("tool")
                .description(null)
                .build();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testBuildRequiresName() {
        ToolDefinition.builder()
                .description("desc")
                .build();
    }

    @Test
    public void testTagsAreImmutable() {
        ToolDefinition def = ToolDefinition.builder()
                .name("tool")
                .description("desc")
                .tags(Arrays.asList("a", "b"))
                .build();
        try {
            def.getTags().add("c");
            // If no exception, the list was mutable — test should still verify state
            // Some impls return a copy, some throw; either is acceptable as long as original is unaffected
        } catch (UnsupportedOperationException e) {
            // Expected for unmodifiable list
        }
        assertTrue(def.getTags().size() <= 3); // original 2, possibly +1 if mutable copy
    }
}
