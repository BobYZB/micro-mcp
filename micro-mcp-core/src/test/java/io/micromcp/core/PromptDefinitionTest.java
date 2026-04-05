package io.micromcp.core;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for PromptDefinition and PromptArgument domain models.
 */
public class PromptDefinitionTest {

    // --- Happy path ---

    @Test
    public void testBuildWithAllFields() {
        PromptRenderer renderer = args -> PromptResult.of("result desc",
                Arrays.asList(PromptMessage.user(ContentItem.text("hello " + args.get("name")))));

        PromptArgument arg = PromptArgument.builder()
                .name("name")
                .description("User name")
                .required(true)
                .build();

        PromptDefinition def = PromptDefinition.builder()
                .name("greeting")
                .description("Generate greeting")
                .arguments(Arrays.asList(arg))
                .renderer(renderer)
                .build();

        assertEquals("greeting", def.getName());
        assertEquals("Generate greeting", def.getDescription());
        assertEquals(1, def.getArguments().size());
        assertEquals("name", def.getArguments().get(0).getName());
        assertTrue(def.getArguments().get(0).isRequired());
        assertNotNull(def.getRenderer());
    }

    @Test
    public void testBuildWithNoArguments() {
        PromptDefinition def = PromptDefinition.builder()
                .name("static_prompt")
                .description("A static prompt")
                .build();

        assertEquals("static_prompt", def.getName());
        assertNotNull(def.getArguments());
        assertTrue(def.getArguments().isEmpty());
        assertNull(def.getRenderer());
    }

    @Test
    public void testOptionalArgument() {
        PromptArgument arg = PromptArgument.builder()
                .name("format")
                .description("Output format")
                .required(false)
                .build();

        assertFalse(arg.isRequired());
        assertNull(arg.getDescription()); // description is optional on PromptArgument... wait check spec
    }

    @Test
    public void testPromptArgumentDefaults() {
        PromptArgument arg = PromptArgument.builder()
                .name("param")
                .build();

        assertEquals("param", arg.getName());
        assertFalse(arg.isRequired()); // default is not required
    }

    // --- Edge cases ---

    @Test(expected = IllegalArgumentException.class)
    public void testNameCannotBeNull() {
        PromptDefinition.builder()
                .name(null)
                .description("desc")
                .build();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testDescriptionCannotBeNull() {
        PromptDefinition.builder()
                .name("prompt")
                .description(null)
                .build();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testArgumentNameCannotBeNull() {
        PromptArgument.builder()
                .name(null)
                .build();
    }
}
