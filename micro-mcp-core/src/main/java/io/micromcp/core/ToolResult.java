package io.micromcp.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents the result of a tool invocation.
 */
public final class ToolResult {

    private final List<ContentItem> content;
    private final boolean error;
    private final Map<String, Object> structuredContent;

    private ToolResult(List<ContentItem> content, boolean error, Map<String, Object> structuredContent) {
        this.content = Collections.unmodifiableList(content);
        this.error = error;
        this.structuredContent = structuredContent == null
                ? null
                : Collections.unmodifiableMap(new LinkedHashMap<String, Object>(structuredContent));
    }

    public static ToolResult text(String text) {
        return new ToolResult(Arrays.asList(ContentItem.text(text)), false, null);
    }

    public static ToolResult error(String message) {
        return new ToolResult(Arrays.asList(ContentItem.text(message)), true, null);
    }

    public static ToolResult of(List<ContentItem> content, boolean isError) {
        return of(content, isError, null);
    }

    public static ToolResult of(List<ContentItem> content, boolean isError,
                                Map<String, Object> structuredContent) {
        if (content == null) {
            throw new IllegalArgumentException("content cannot be null");
        }
        return new ToolResult(content, isError, structuredContent);
    }

    public List<ContentItem> getContent() {
        return content;
    }

    public boolean isError() {
        return error;
    }

    public Map<String, Object> getStructuredContent() {
        return structuredContent;
    }
}
