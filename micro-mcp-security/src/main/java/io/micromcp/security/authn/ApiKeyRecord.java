package io.micromcp.security.authn;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Record associated with an API key.
 */
public class ApiKeyRecord {

    private final String principal;
    private final Set<String> roles;

    public ApiKeyRecord(String principal, List<String> roles) {
        this.principal = principal;
        this.roles = roles != null
                ? Collections.unmodifiableSet(new HashSet<String>(roles))
                : Collections.<String>emptySet();
    }

    public String getPrincipal() {
        return principal;
    }

    public Set<String> getRoles() {
        return roles;
    }
}
