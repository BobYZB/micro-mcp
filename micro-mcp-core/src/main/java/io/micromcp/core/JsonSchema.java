package io.micromcp.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class JsonSchema {
    private String type;
    private List<String> required;
    private String description;

    public JsonSchema() {
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public List<String> getRequired() {
        return required == null ? Collections.emptyList() : Collections.unmodifiableList(required);
    }

    public void setRequired(List<String> required) {
        this.required = required == null ? null : new ArrayList<String>(required);
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
