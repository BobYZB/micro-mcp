package io.micromcp.security;

/**
 * Configuration for rate limiting.
 */
public class RateLimitConfig {

    private boolean enabled = false;
    private int maxRequests = 100;
    private long windowMs = 60000;
    private RateLimitKeyStrategy keyStrategy = RateLimitKeyStrategy.BY_SESSION;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getMaxRequests() {
        return maxRequests;
    }

    public void setMaxRequests(int maxRequests) {
        this.maxRequests = maxRequests;
    }

    public long getWindowMs() {
        return windowMs;
    }

    public void setWindowMs(long windowMs) {
        this.windowMs = windowMs;
    }

    public RateLimitKeyStrategy getKeyStrategy() {
        return keyStrategy;
    }

    public void setKeyStrategy(RateLimitKeyStrategy keyStrategy) {
        this.keyStrategy = keyStrategy != null ? keyStrategy : RateLimitKeyStrategy.BY_SESSION;
    }
}
