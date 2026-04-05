package io.micromcp.scanner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable result of a classpath scan.
 * Contains classes classified by their MCP annotations.
 */
public final class ScanResult {

    private final List<Class<?>> toolClasses;
    private final List<Class<?>> resourceClasses;
    private final List<Class<?>> promptClasses;

    ScanResult(List<Class<?>> toolClasses,
               List<Class<?>> resourceClasses,
               List<Class<?>> promptClasses) {
        this.toolClasses = Collections.unmodifiableList(new ArrayList<Class<?>>(toolClasses));
        this.resourceClasses = Collections.unmodifiableList(new ArrayList<Class<?>>(resourceClasses));
        this.promptClasses = Collections.unmodifiableList(new ArrayList<Class<?>>(promptClasses));
    }

    /**
     * Classes annotated with {@code @McpToolSource} or {@code @McpExpose}.
     */
    public List<Class<?>> getToolClasses() {
        return toolClasses;
    }

    /**
     * Classes annotated with {@code @McpResourceSource}.
     */
    public List<Class<?>> getResourceClasses() {
        return resourceClasses;
    }

    /**
     * Classes that contain at least one method annotated with {@code @McpPrompt}.
     */
    public List<Class<?>> getPromptClasses() {
        return promptClasses;
    }
}
