package io.micromcp.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ToolDefinition {
    private String name;
    private String description;
    private JsonSchema inputSchema;
    private ToolInvoker invoker;
    private List<String> tags;

    public ToolDefinition() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public JsonSchema getInputSchema() {
        return inputSchema;
    }

    public void setInputSchema(JsonSchema inputSchema) {
        this.inputSchema = inputSchema;
    }

    public ToolInvoker getInvoker() {
        return invoker;
    }

    public void setInvoker(ToolInvoker invoker) {
        this.invoker = invoker;
    }

    public List<String> getTags() {
        return tags == null ? Collections.emptyList() : Collections.unmodifiableList(tags);
    }

    public void setTags(List<String> tags) {
        this.tags = tags == null ? null : new ArrayList<String>(tags);
    }
}
