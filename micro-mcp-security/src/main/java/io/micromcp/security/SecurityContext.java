package io.micromcp.security;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Security context produced by an {@link Authenticator} and consumed by
 * {@link Authorizer}s and {@link RateLimiter}s.
 */
public class SecurityContext {

    private final String principal;
    private final Set<String> roles;
    private final Map<String, Object> claims;
    private final long authenticatedAt;

    public SecurityContext(String principal, Set<String> roles,
                           Map<String, Object> claims, long authenticatedAt) {
        this.principal = principal;
        this.roles = roles != null
                ? Collections.unmodifiableSet(new HashSet<String>(roles))
                : Collections.<String>emptySet();
        this.claims = claims != null
                ? Collections.unmodifiableMap(new HashMap<String, Object>(claims))
                : Collections.<String, Object>emptyMap();
        this.authenticatedAt = authenticatedAt;
    }

    public String getPrincipal() {
        return principal;
    }

    public Set<String> getRoles() {
        return roles;
    }

    public Map<String, Object> getClaims() {
        return claims;
    }

    public long getAuthenticatedAt() {
        return authenticatedAt;
    }

    /**
     * Returns an anonymous context with no principal and no roles.
     */
    public static SecurityContext anonymous() {
        return new SecurityContext(null, null, null, 0);
    }
}
