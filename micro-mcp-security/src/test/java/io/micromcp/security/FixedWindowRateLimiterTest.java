package io.micromcp.security;

import org.junit.Test;
import static org.junit.Assert.*;

public class FixedWindowRateLimiterTest {

    @Test
    public void testAllowsUpToMaxRequests() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(3, 1000);
        assertTrue(limiter.tryAcquire("k"));
        assertTrue(limiter.tryAcquire("k"));
        assertTrue(limiter.tryAcquire("k"));
    }

    @Test
    public void testBlocksAfterMax() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(2, 1000);
        limiter.tryAcquire("k");
        limiter.tryAcquire("k");
        assertFalse(limiter.tryAcquire("k"));
    }

    @Test
    public void testResetClearsCount() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(1, 1000);
        limiter.tryAcquire("k");
        assertFalse(limiter.tryAcquire("k"));
        limiter.reset("k");
        assertTrue(limiter.tryAcquire("k"));
    }

    @Test
    public void testDifferentKeysIndependent() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(1, 1000);
        assertTrue(limiter.tryAcquire("a"));
        assertTrue(limiter.tryAcquire("b"));
        assertFalse(limiter.tryAcquire("a"));
    }

    @Test
    public void testWindowResetsAfterExpiry() throws Exception {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(1, 100);
        assertTrue(limiter.tryAcquire("k"));
        assertFalse(limiter.tryAcquire("k"));
        Thread.sleep(150);
        assertTrue(limiter.tryAcquire("k"));
    }

    @Test
    public void testGetRetryAfterMsPositive() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(1, 1000);
        limiter.tryAcquire("k");
        limiter.tryAcquire("k");
        assertTrue(limiter.getRetryAfterMs("k") > 0);
    }

    @Test
    public void testGetRetryAfterMsUnknownKeyZero() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(1, 1000);
        assertEquals(0, limiter.getRetryAfterMs("unknown"));
    }
}
