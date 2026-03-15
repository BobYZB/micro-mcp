package io.micromcp.core;

import java.util.Map;

@FunctionalInterface
public interface PromptRenderer {
    PromptResult render(Map<String, String> arguments);
}
