package io.micromcp.core;

/**
 * Lifecycle interface for components that can be started and stopped.
 */
public interface Lifecycle {

    void start() throws McpException;

    void stop();

    boolean isRunning();
}
