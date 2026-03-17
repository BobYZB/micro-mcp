package io.micromcp.security;

import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class FixedWindowRateLimiter implements RateLimiter {
    private final int maxRequests;
    private final long windowMs;
    private final ConcurrentHashMap<String, AtomicInteger> counts = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> windowStart = new ConcurrentHashMap<>();

    public FixedWindowRateLimiter(int maxRequests, long windowMs) {
        this.maxRequests = maxRequests;
        this.windowMs = windowMs;
    }

    @Override
    public boolean tryAcquire(String key) {
        long now = System.currentTimeMillis();
        windowStart.putIfAbsent(key, now);
        counts.putIfAbsent(key, new AtomicInteger(0));

        long start = windowStart.get(key);
        if (now - start >= windowMs) {
            windowStart.put(key, now);
            counts.get(key).set(0);
        }
        return counts.get(key).incrementAndGet() <= maxRequests;
    }

    @Override
    public long getRetryAfterMs(String key) {
        Long start = windowStart.get(key);
        if (start == null) return 0;
        long remaining = windowMs - (System.currentTimeMillis() - start);
        return Math.max(0, remaining);
    }

    @Override
    public void reset(String key) {
        counts.remove(key);
        windowStart.remove(key);
    }
}
