package io.micromcp.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Represents the result of a tool invocation.
 */
public final class ToolResult {

    private final List<ContentItem> content;
    private final boolean error;

    private ToolResult(List<ContentItem> content, boolean error) {
        this.content = Collections.unmodifiableList(content);
        this.error = error;
    }

    public static ToolResult text(String text) {
        return new ToolResult(Arrays.asList(ContentItem.text(text)), false);
    }

    public static ToolResult error(String message) {
        return new ToolResult(Arrays.asList(ContentItem.text(message)), true);
    }

    public static ToolResult of(List<ContentItem> content, boolean isError) {
        if (content == null) {
            throw new IllegalArgumentException("content cannot be null");
        }
        return new ToolResult(content, isError);
    }

    public List<ContentItem> getContent() {
        return content;
    }

    public boolean isError() {
        return error;
    }
}
