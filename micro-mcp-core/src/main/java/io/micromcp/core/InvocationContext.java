package io.micromcp.core;

import java.util.function.BooleanSupplier;

/**
 * Context passed to a tool invocation, carrying progress reporting capability
 * and the optional progress token from the MCP client request.
 */
public final class InvocationContext {

    private static final ProgressReporter NO_OP_REPORTER = new ProgressReporter() {
        @Override
        public void report(double progress, Double total) {
            // no-op
        }
    };

    private final String progressToken;
    private final ProgressReporter reporter;
    private final BooleanSupplier cancellationSignal;

    private InvocationContext(String progressToken, ProgressReporter reporter,
                              BooleanSupplier cancellationSignal) {
        this.progressToken = progressToken;
        this.reporter = reporter;
        this.cancellationSignal = cancellationSignal;
    }

    /**
     * Creates a context with no progress tracking.
     */
    public static InvocationContext empty() {
        return new InvocationContext(null, NO_OP_REPORTER, () -> false);
    }

    /**
     * Creates a context with a progress token and reporter.
     *
     * @param progressToken the token from the client's _meta.progressToken
     * @param reporter      callback that sends notifications/progress to the client
     */
    public static InvocationContext withProgress(String progressToken, ProgressReporter reporter) {
        return new InvocationContext(progressToken, reporter, () -> false);
    }

    public static InvocationContext withCancellation(BooleanSupplier cancellationSignal) {
        return new InvocationContext(null, NO_OP_REPORTER, cancellationSignal);
    }

    public static InvocationContext withProgressAndCancellation(String progressToken,
                                                               ProgressReporter reporter,
                                                               BooleanSupplier cancellationSignal) {
        return new InvocationContext(progressToken, reporter, cancellationSignal);
    }

    /**
     * Returns the progress token, or null if not provided by the client.
     */
    public String getProgressToken() {
        return progressToken;
    }

    /**
     * Returns the progress reporter. Always non-null (no-op if not set).
     */
    public ProgressReporter getReporter() {
        return reporter;
    }

    public boolean isCancelled() {
        return cancellationSignal.getAsBoolean();
    }

    public void throwIfCancelled() throws ToolInvocationException {
        if (isCancelled()) {
            throw new ToolInvocationException("Invocation cancelled");
        }
    }
}
