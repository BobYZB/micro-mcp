package io.micromcp.security;

/**
 * Strategy for computing the rate-limit key.
 */
public enum RateLimitKeyStrategy {

    /** Rate limit by transport session id. */
    BY_SESSION,

    /** Rate limit by authenticated principal. */
    BY_USER,

    /** Rate limit by target resource (tool name / resource URI). */
    BY_TOOL,

    /** Rate limit by the combination of principal and resource. */
    COMBINED
}
