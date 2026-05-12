package io.micromcp.core;

/**
 * A single message in a prompt result, with a role and content.
 */
public final class PromptMessage {

    private final String role;
    private final ContentItem content;

    private PromptMessage(String role, ContentItem content) {
        this.role = role;
        this.content = content;
    }

    public static PromptMessage user(ContentItem content) {
        return new PromptMessage("user", content);
    }

    public static PromptMessage assistant(ContentItem content) {
        return new PromptMessage("assistant", content);
    }

    public String getRole() {
        return role;
    }

    public ContentItem getContent() {
        return content;
    }
}
