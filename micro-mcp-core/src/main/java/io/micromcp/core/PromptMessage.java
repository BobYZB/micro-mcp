package io.micromcp.core;

public class PromptMessage {
    private String role;
    private ContentItem content;

    public PromptMessage() {
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public ContentItem getContent() {
        return content;
    }

    public void setContent(ContentItem content) {
        this.content = content;
    }
}
