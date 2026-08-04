package io.micromcp.security.ratelimit;

import io.micromcp.security.RateLimitConfig;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FixedWindowRateLimiterTest {

    @Test
    public void testAllowsUpToLimit() {
        FixedWindowRateLimiter limiter = createLimiter(2, 60000);

        assertTrue(limiter.tryAcquire("k"));
        assertTrue(limiter.tryAcquire("k"));
        assertFalse(limiter.tryAcquire("k"));
    }

    @Test
    public void testWindowResets() {
        MutableClock clock = new MutableClock(Instant.now());
        RateLimitConfig config = new RateLimitConfig();
        config.setEnabled(true);
        config.setMaxRequests(1);
        config.setWindowMs(1000);
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(config, clock);

        assertTrue(limiter.tryAcquire("k"));
        assertFalse(limiter.tryAcquire("k"));

        clock.advance(1000);
        assertTrue(limiter.tryAcquire("k"));
    }

    @Test
    public void testRetryAfterMs() {
        MutableClock clock = new MutableClock(Instant.now());
        RateLimitConfig config = new RateLimitConfig();
        config.setEnabled(true);
        config.setMaxRequests(1);
        config.setWindowMs(5000);
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(config, clock);

        assertTrue(limiter.tryAcquire("k"));
        assertFalse(limiter.tryAcquire("k"));
        assertEquals(5000, limiter.getRetryAfterMs("k"));

        clock.advance(3000);
        assertEquals(2000, limiter.getRetryAfterMs("k"));
    }

    @Test
    public void testReset() {
        FixedWindowRateLimiter limiter = createLimiter(1, 60000);
        assertTrue(limiter.tryAcquire("k"));
        assertFalse(limiter.tryAcquire("k"));
        limiter.reset("k");
        assertTrue(limiter.tryAcquire("k"));
    }

    @Test
    public void testIndependentKeys() {
        FixedWindowRateLimiter limiter = createLimiter(1, 60000);
        assertTrue(limiter.tryAcquire("a"));
        assertFalse(limiter.tryAcquire("a"));
        assertTrue(limiter.tryAcquire("b"));
    }

    @Test
    public void testExpiredWindowsAreCleanedUp() {
        MutableClock clock = new MutableClock(Instant.now());
        RateLimitConfig config = new RateLimitConfig();
        config.setEnabled(true);
        config.setMaxRequests(1);
        config.setWindowMs(1000);
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(config, clock);

        assertTrue(limiter.tryAcquire("a"));
        assertEquals(1, limiter.windowCount());

        clock.advance(1000);
        assertTrue(limiter.tryAcquire("b"));
        assertEquals("Expired window for 'a' should have been removed", 1, limiter.windowCount());
        assertTrue("Fresh window for 'a' should allow request", limiter.tryAcquire("a"));
    }

    private FixedWindowRateLimiter createLimiter(int maxRequests, long windowMs) {
        RateLimitConfig config = new RateLimitConfig();
        config.setEnabled(true);
        config.setMaxRequests(maxRequests);
        config.setWindowMs(windowMs);
        return new FixedWindowRateLimiter(config);
    }

    private static final class MutableClock extends Clock {
        private Instant instant;
        private final ZoneId zone = ZoneId.of("UTC");

        MutableClock(Instant instant) {
            this.instant = instant;
        }

        void advance(long millis) {
            this.instant = instant.plusMillis(millis);
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
