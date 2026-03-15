package io.micromcp.scanner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ScanResult {
    private final List<Class<?>> toolClasses;
    private final List<Class<?>> resourceClasses;
    private final List<Class<?>> promptClasses;

    public ScanResult(List<Class<?>> toolClasses, List<Class<?>> resourceClasses, List<Class<?>> promptClasses) {
        this.toolClasses = Collections.unmodifiableList(new ArrayList<Class<?>>(toolClasses));
        this.resourceClasses = Collections.unmodifiableList(new ArrayList<Class<?>>(resourceClasses));
        this.promptClasses = Collections.unmodifiableList(new ArrayList<Class<?>>(promptClasses));
    }

    public List<Class<?>> getToolClasses() {
        return toolClasses;
    }

    public List<Class<?>> getResourceClasses() {
        return resourceClasses;
    }

    public List<Class<?>> getPromptClasses() {
        return promptClasses;
    }
}
