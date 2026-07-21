package io.micromcp.core;

import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for ToolInvoker, InvocationContext, and ProgressReporter.
 */
public class ToolInvokerTest {

    // --- Happy path ---

    @Test
    public void testInvokeWithEmptyArgs() throws ToolInvocationException {
        ToolInvoker invoker = (args, ctx) -> ToolResult.text("result");

        ToolResult result = invoker.invoke(Collections.emptyMap(), InvocationContext.empty());

        assertNotNull(result);
        assertEquals("result", result.getContent().get(0).getText());
        assertFalse(result.isError());
    }

    @Test
    public void testInvokeWithArguments() throws ToolInvocationException {
        ToolInvoker invoker = (args, ctx) -> {
            String name = (String) args.get("name");
            return ToolResult.text("Hello, " + name);
        };

        Map<String, Object> args = new HashMap<String, Object>();
        args.put("name", "Bob");

        ToolResult result = invoker.invoke(args, InvocationContext.empty());
        assertEquals("Hello, Bob", result.getContent().get(0).getText());
    }

    @Test
    public void testInvokeWithProgressToken() throws ToolInvocationException {
        final int[] reportCount = {0};

        ProgressReporter reporter = (progress, total) -> reportCount[0]++;

        InvocationContext ctx = InvocationContext.withProgress("token-123", reporter);

        ToolInvoker invoker = (args, context) -> {
            context.getReporter().report(0.5, 1.0);
            context.getReporter().report(1.0, 1.0);
            return ToolResult.text("done");
        };

        invoker.invoke(Collections.emptyMap(), ctx);
        assertEquals(2, reportCount[0]);
    }

    @Test
    public void testInvocationContextHasProgressToken() {
        InvocationContext ctx = InvocationContext.withProgress("my-token", (p, t) -> {});
        assertEquals("my-token", ctx.getProgressToken());
        assertNotNull(ctx.getReporter());
    }

    @Test
    public void testEmptyContextHasNullToken() {
        InvocationContext ctx = InvocationContext.empty();
        assertNull(ctx.getProgressToken());
        assertNotNull(ctx.getReporter()); // reporter is always non-null (no-op by default)
    }

    @Test
    public void testNoOpReporterDoesNotThrow() {
        InvocationContext ctx = InvocationContext.empty();
        ctx.getReporter().report(0.5, null);   // total is optional
        ctx.getReporter().report(1.0, 1.0);
    }

    @Test
    public void testProgressReporterWithNullTotal() {
        final Double[] capturedTotal = {Double.MIN_VALUE};
        ProgressReporter reporter = (progress, total) -> capturedTotal[0] = total;

        InvocationContext ctx = InvocationContext.withProgress("t", reporter);
        ctx.getReporter().report(0.3, null);

        assertNull(capturedTotal[0]);
    }

    @Test
    public void testInvocationContextReportsCancellation() {
        InvocationContext ctx = InvocationContext.withCancellation(() -> true);

        assertTrue(ctx.isCancelled());
    }

    @Test(expected = ToolInvocationException.class)
    public void testThrowIfCancelledThrowsToolInvocationException() throws ToolInvocationException {
        InvocationContext ctx = InvocationContext.withCancellation(() -> true);

        ctx.throwIfCancelled();
    }

    // --- Error handling ---

    @Test(expected = ToolInvocationException.class)
    public void testInvokerCanThrowToolInvocationException() throws ToolInvocationException {
        ToolInvoker invoker = (args, ctx) -> {
            throw new ToolInvocationException("Service unavailable");
        };
        invoker.invoke(Collections.emptyMap(), InvocationContext.empty());
    }

    @Test
    public void testToolInvocationExceptionMessage() {
        ToolInvocationException ex = new ToolInvocationException("DB connection failed");
        assertEquals("DB connection failed", ex.getMessage());
    }

    @Test
    public void testToolInvocationExceptionWithCause() {
        RuntimeException cause = new RuntimeException("timeout");
        ToolInvocationException ex = new ToolInvocationException("Invoke failed", cause);
        assertEquals(cause, ex.getCause());
    }
}
