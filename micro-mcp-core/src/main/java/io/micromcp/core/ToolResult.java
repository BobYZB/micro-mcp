package io.micromcp.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ToolResult {
    private List<ContentItem> content;
    private boolean isError;

    public ToolResult() {
    }

    public List<ContentItem> getContent() {
        return content == null ? Collections.emptyList() : Collections.unmodifiableList(content);
    }

    public void setContent(List<ContentItem> content) {
        this.content = content == null ? null : new ArrayList<ContentItem>(content);
    }

    public boolean isError() {
        return isError;
    }

    public void setError(boolean error) {
        isError = error;
    }
}
