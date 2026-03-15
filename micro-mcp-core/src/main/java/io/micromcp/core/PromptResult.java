package io.micromcp.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PromptResult {
    private String description;
    private List<PromptMessage> messages;

    public PromptResult() {
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<PromptMessage> getMessages() {
        return messages == null ? Collections.emptyList() : Collections.unmodifiableList(messages);
    }

    public void setMessages(List<PromptMessage> messages) {
        this.messages = messages == null ? null : new ArrayList<PromptMessage>(messages);
    }
}
