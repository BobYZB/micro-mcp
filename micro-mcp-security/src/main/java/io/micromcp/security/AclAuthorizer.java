package io.micromcp.security;

import java.util.*;

public class AclAuthorizer implements Authorizer {
    // principal -> allowed tool names
    private final Map<String, Set<String>> acl = new HashMap<>();

    public void allow(String principal, String toolName) {
        acl.computeIfAbsent(principal, k -> new HashSet<>()).add(toolName);
    }

    @Override
    public boolean authorize(SecurityContext ctx, String resource, String action) {
        Set<String> allowed = acl.getOrDefault(ctx.getPrincipal(), Collections.emptySet());
        return allowed.contains("*") || allowed.contains(resource);
    }
}
