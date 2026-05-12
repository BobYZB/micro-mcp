package io.micromcp.core;

import java.util.Map;

/**
 * Functional interface for rendering an MCP prompt template.
 */
public interface PromptRenderer {

    /**
     * Renders the prompt template with the given arguments.
     *
     * @param arguments key-value pairs matching the prompt's argument definitions
     * @return          the rendered prompt result
     */
    PromptResult render(Map<String, String> arguments);
}
