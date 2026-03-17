package io.micromcp.security;

import org.junit.Test;
import static org.junit.Assert.*;

public class SlidingWindowRateLimiterTest {

    @Test
    public void testAllowsUpToMax() {
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(3, 1000);
        assertTrue(limiter.tryAcquire("k"));
        assertTrue(limiter.tryAcquire("k"));
        assertTrue(limiter.tryAcquire("k"));
    }

    @Test
    public void testBlocksAfterMax() {
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(2, 1000);
        limiter.tryAcquire("k");
        limiter.tryAcquire("k");
        assertFalse(limiter.tryAcquire("k"));
    }

    @Test
    public void testResetClearsState() {
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(1, 1000);
        limiter.tryAcquire("k");
        assertFalse(limiter.tryAcquire("k"));
        limiter.reset("k");
        assertTrue(limiter.tryAcquire("k"));
    }

    @Test
    public void testSlidingWindowExpiry() throws Exception {
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(1, 100);
        assertTrue(limiter.tryAcquire("k"));
        assertFalse(limiter.tryAcquire("k"));
        Thread.sleep(150);
        assertTrue(limiter.tryAcquire("k"));
    }

    @Test
    public void testDifferentKeysIndependent() {
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(1, 1000);
        assertTrue(limiter.tryAcquire("a"));
        assertTrue(limiter.tryAcquire("b"));
    }

    @Test
    public void testRetryAfterMsPositiveWhenBlocked() {
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(1, 1000);
        limiter.tryAcquire("k");
        assertTrue(limiter.getRetryAfterMs("k") > 0);
    }
}
