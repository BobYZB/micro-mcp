package io.micromcp.core;

import java.util.Collections;
import java.util.List;

/**
 * Represents the rendered result of a prompt template.
 */
public final class PromptResult {

    private final String description;
    private final List<PromptMessage> messages;

    private PromptResult(String description, List<PromptMessage> messages) {
        this.description = description;
        this.messages = Collections.unmodifiableList(messages);
    }

    public static PromptResult of(String description, List<PromptMessage> messages) {
        return new PromptResult(description, messages);
    }

    public String getDescription() {
        return description;
    }

    public List<PromptMessage> getMessages() {
        return messages;
    }
}
