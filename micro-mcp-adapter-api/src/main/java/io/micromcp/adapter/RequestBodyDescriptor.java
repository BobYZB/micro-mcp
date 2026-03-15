package io.micromcp.adapter;

import java.util.HashMap;
import java.util.Map;

public class RequestBodyDescriptor {
    private boolean required;
    private Map<String, String> properties = new HashMap<>();
    private boolean isSimple;

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public Map<String, String> getProperties() {
        return properties;
    }

    public void setProperties(Map<String, String> properties) {
        this.properties = properties;
    }

    public boolean isSimple() {
        return isSimple;
    }

    public void setSimple(boolean simple) {
        isSimple = simple;
    }
}
