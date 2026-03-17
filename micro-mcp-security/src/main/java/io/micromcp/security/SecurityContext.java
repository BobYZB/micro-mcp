package io.micromcp.security;

import java.util.*;

public class SecurityContext {
    private String principal;
    private List<String> roles;
    private Map<String, String> claims;
    private long authenticatedAt;

    public SecurityContext(String principal, List<String> roles, Map<String, String> claims) {
        this.principal = principal;
        this.roles = roles != null ? new ArrayList<>(roles) : new ArrayList<>();
        this.claims = claims != null ? new HashMap<>(claims) : new HashMap<>();
        this.authenticatedAt = System.currentTimeMillis();
    }

    public String getPrincipal() { return principal; }
    public List<String> getRoles() { return Collections.unmodifiableList(roles); }
    public Map<String, String> getClaims() { return Collections.unmodifiableMap(claims); }
    public long getAuthenticatedAt() { return authenticatedAt; }
}
