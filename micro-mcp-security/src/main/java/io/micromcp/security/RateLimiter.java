package io.micromcp.security;

public interface RateLimiter {
    boolean tryAcquire(String key);
    long getRetryAfterMs(String key);
    void reset(String key);
}
