package io.micromcp.security;

import java.util.concurrent.*;

public class SlidingWindowRateLimiter implements RateLimiter {
    private final int maxRequests;
    private final long windowMs;
    private final ConcurrentHashMap<String, ConcurrentLinkedDeque<Long>> timestamps = new ConcurrentHashMap<>();

    public SlidingWindowRateLimiter(int maxRequests, long windowMs) {
        this.maxRequests = maxRequests;
        this.windowMs = windowMs;
    }

    @Override
    public boolean tryAcquire(String key) {
        long now = System.currentTimeMillis();
        timestamps.putIfAbsent(key, new ConcurrentLinkedDeque<>());
        ConcurrentLinkedDeque<Long> deque = timestamps.get(key);

        // Remove expired timestamps
        while (!deque.isEmpty() && now - deque.peekFirst() >= windowMs) {
            deque.pollFirst();
        }
        if (deque.size() < maxRequests) {
            deque.addLast(now);
            return true;
        }
        return false;
    }

    @Override
    public long getRetryAfterMs(String key) {
        ConcurrentLinkedDeque<Long> deque = timestamps.get(key);
        if (deque == null || deque.isEmpty()) return 0;
        long oldest = deque.peekFirst();
        return Math.max(0, windowMs - (System.currentTimeMillis() - oldest));
    }

    @Override
    public void reset(String key) {
        timestamps.remove(key);
    }
}
