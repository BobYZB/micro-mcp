package io.micromcp.core;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;

import static org.junit.Assert.*;

public class PromptDefinitionTest {

    @Test
    public void testNameAndDescription() {
        PromptDefinition prompt = new PromptDefinition();
        prompt.setName("greet");
        prompt.setDescription("生成问候语");
        assertEquals("greet", prompt.getName());
        assertEquals("生成问候语", prompt.getDescription());
    }

    @Test
    public void testArgumentsImmutable() {
        PromptArgument arg = new PromptArgument();
        arg.setName("username");
        arg.setRequired(true);

        PromptDefinition prompt = new PromptDefinition();
        prompt.setArguments(Collections.singletonList(arg));

        try {
            prompt.getArguments().add(new PromptArgument());
            fail("Should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException e) {
            // expected
        }
    }

    @Test
    public void testArgumentsDefensiveCopy() {
        java.util.List<PromptArgument> original = new java.util.ArrayList<>();
        original.add(new PromptArgument());
        PromptDefinition prompt = new PromptDefinition();
        prompt.setArguments(original);
        original.add(new PromptArgument());
        assertEquals(1, prompt.getArguments().size());
    }

    @Test
    public void testArgumentsEmptyWhenNull() {
        PromptDefinition prompt = new PromptDefinition();
        assertNotNull(prompt.getArguments());
        assertTrue(prompt.getArguments().isEmpty());
    }

    @Test
    public void testRendererFunctionalInterface() {
        PromptDefinition prompt = new PromptDefinition();
        PromptResult expected = new PromptResult();
        prompt.setRenderer(args -> expected);
        assertSame(expected, prompt.getRenderer().render(new HashMap<>()));
    }

    @Test
    public void testRendererIsNullByDefault() {
        PromptDefinition prompt = new PromptDefinition();
        assertNull(prompt.getRenderer());
    }
}
