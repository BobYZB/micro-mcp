package io.micromcp.scanner.fixture.prompts;

import io.micromcp.core.annotation.McpPrompt;

public class GreetingPromptSource {

    @McpPrompt(name = "greeting", description = "Generate greeting")
    public void greet() {}

    @McpPrompt(name = "farewell", description = "Generate farewell")
    public void farewell() {}

    // no annotation — should not trigger prompt classification
    public void helper() {}
}
