package io.micromcp.core;

public interface Lifecycle {
    void start() throws McpException;
    void stop();
    boolean isRunning();
}
