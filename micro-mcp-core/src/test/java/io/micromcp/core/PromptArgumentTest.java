package io.micromcp.core;

import org.junit.Test;
import static org.junit.Assert.*;

public class PromptArgumentTest {

    @Test
    public void testRequiredArgument() {
        PromptArgument arg = new PromptArgument();
        arg.setName("username");
        arg.setDescription("用户名");
        arg.setRequired(true);

        assertEquals("username", arg.getName());
        assertEquals("用户名", arg.getDescription());
        assertTrue(arg.isRequired());
    }

    @Test
    public void testOptionalArgument() {
        PromptArgument arg = new PromptArgument();
        arg.setName("greeting");
        arg.setRequired(false);
        assertFalse(arg.isRequired());
    }

    @Test
    public void testDefaultNotRequired() {
        PromptArgument arg = new PromptArgument();
        assertFalse(arg.isRequired());
    }
}
