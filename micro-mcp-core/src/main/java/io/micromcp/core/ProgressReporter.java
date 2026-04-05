package io.micromcp.core;

/**
 * Callback for reporting progress of a long-running tool invocation.
 * Used to send MCP notifications/progress messages to the client.
 */
public interface ProgressReporter {

    /**
     * Reports current progress.
     *
     * @param progress current progress value (must increase with each call)
     * @param total    total expected value, or null if unknown
     */
    void report(double progress, Double total);
}
