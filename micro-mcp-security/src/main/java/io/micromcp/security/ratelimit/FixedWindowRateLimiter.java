package io.micromcp.security.ratelimit;

import io.micromcp.security.RateLimitConfig;
import io.micromcp.security.RateLimiter;

import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Fixed-window rate limiter with lazy cleanup of expired windows.
 */
public class FixedWindowRateLimiter implements RateLimiter {

    private final RateLimitConfig config;
    private final Clock clock;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<String, Window>();

    public FixedWindowRateLimiter(RateLimitConfig config) {
        this(config, Clock.systemUTC());
    }

    FixedWindowRateLimiter(RateLimitConfig config, Clock clock) {
        this.config = config;
        this.clock = clock;
    }

    @Override
    public boolean tryAcquire(String key) {
        if (key == null) {
            key = "";
        }
        long now = clock.millis();
        Window window = windows.get(key);
        if (window == null) {
            Window created = new Window(now);
            Window existing = windows.putIfAbsent(key, created);
            window = existing != null ? existing : created;
        }
        boolean acquired;
        synchronized (window) {
            if (now - window.start >= config.getWindowMs()) {
                window.start = now;
                window.count.set(0);
            }
            int current = window.count.get();
            if (current < config.getMaxRequests()) {
                window.count.incrementAndGet();
                acquired = true;
            } else {
                acquired = false;
            }
        }
        cleanupExpiredWindows(now);
        return acquired;
    }

    @Override
    public long getRetryAfterMs(String key) {
        if (key == null) {
            key = "";
        }
        Window window = windows.get(key);
        if (window == null) {
            return 0;
        }
        long now = clock.millis();
        long retryAfter = window.start + config.getWindowMs() - now;
        return Math.max(0, retryAfter);
    }

    @Override
    public void reset(String key) {
        if (key == null) {
            key = "";
        }
        windows.remove(key);
    }

    /**
     * Removes windows that have already expired so the map does not grow
     * unbounded. Called lazily after each acquisition.
     */
    private void cleanupExpiredWindows(long now) {
        for (Map.Entry<String, Window> entry : windows.entrySet()) {
            if (now - entry.getValue().start >= config.getWindowMs()) {
                windows.remove(entry.getKey(), entry.getValue());
            }
        }
    }

    /**
     * Returns the current number of tracked windows. Package-private for tests.
     */
    int windowCount() {
        return windows.size();
    }

    private static final class Window {
        long start;
        final AtomicInteger count = new AtomicInteger(0);

        Window(long start) {
            this.start = start;
        }
    }
}
