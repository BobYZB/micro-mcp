package io.micromcp.security;

/**
 * Authorizes an authenticated principal to perform an action on a resource.
 */
public interface Authorizer {

    /**
     * @param securityContext the authenticated context (may be anonymous)
     * @param resource        the resource being accessed (e.g. tool name or URI)
     * @param action          the action being attempted (e.g. "call", "read")
     * @return true if allowed, false otherwise
     */
    boolean authorize(SecurityContext securityContext, String resource, String action);
}
