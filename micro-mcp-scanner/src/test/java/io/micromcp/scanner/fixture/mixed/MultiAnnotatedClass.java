package io.micromcp.scanner.fixture.mixed;

import io.micromcp.core.annotation.McpPrompt;
import io.micromcp.core.annotation.McpResourceSource;
import io.micromcp.core.annotation.McpToolSource;

/**
 * A class with both @McpToolSource and a @McpPrompt method.
 * Should appear in both toolClasses and promptClasses.
 */
@McpToolSource
@McpResourceSource
public class MultiAnnotatedClass {

    @McpPrompt(name = "mixed_prompt", description = "A mixed prompt")
    public void prompt() {}
}
