package io.micromcp.security.ratelimit;

import io.micromcp.security.RateLimitConfig;
import io.micromcp.security.RateLimiter;

import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Fixed-window rate limiter.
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
        synchronized (window) {
            if (now - window.start >= config.getWindowMs()) {
                window.start = now;
                window.count.set(0);
            }
            int current = window.count.get();
            if (current < config.getMaxRequests()) {
                window.count.incrementAndGet();
                return true;
            }
            return false;
        }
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

    private static final class Window {
        long start;
        final AtomicInteger count = new AtomicInteger(0);

        Window(long start) {
            this.start = start;
        }
    }
}
