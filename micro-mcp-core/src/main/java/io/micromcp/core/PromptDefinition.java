package io.micromcp.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PromptDefinition {
    private String name;
    private String description;
    private List<PromptArgument> arguments;
    private PromptRenderer renderer;

    public PromptDefinition() {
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

    public List<PromptArgument> getArguments() {
        return arguments == null ? Collections.emptyList() : Collections.unmodifiableList(arguments);
    }

    public void setArguments(List<PromptArgument> arguments) {
        this.arguments = arguments == null ? null : new ArrayList<PromptArgument>(arguments);
    }

    public PromptRenderer getRenderer() {
        return renderer;
    }

    public void setRenderer(PromptRenderer renderer) {
        this.renderer = renderer;
    }
}
