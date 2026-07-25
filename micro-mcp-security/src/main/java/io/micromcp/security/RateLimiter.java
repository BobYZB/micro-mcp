package io.micromcp.security;

/**
 * Rate limiter that controls request concurrency per key.
 */
public interface RateLimiter {

    /**
     * Attempts to acquire a permit for the given key.
     *
     * @return true if the request is allowed, false if rate limited
     */
    boolean tryAcquire(String key);

    /**
     * Returns the number of milliseconds until the next request for {@code key}
     * is likely to be allowed. Returns 0 if no rate limit is currently active.
     */
    long getRetryAfterMs(String key);

    /**
     * Resets the rate-limit state for the given key.
     */
    void reset(String key);
}
