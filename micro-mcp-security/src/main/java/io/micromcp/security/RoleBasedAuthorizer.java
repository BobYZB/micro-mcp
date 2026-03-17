package io.micromcp.security;

import java.util.*;

public class RoleBasedAuthorizer implements Authorizer {
    // role -> list of tool name patterns (supports * wildcard)
    private final Map<String, List<String>> rolePermissions = new HashMap<>();

    public void addPermission(String role, String toolPattern) {
        rolePermissions.computeIfAbsent(role, k -> new ArrayList<>()).add(toolPattern);
    }

    @Override
    public boolean authorize(SecurityContext ctx, String resource, String action) {
        for (String role : ctx.getRoles()) {
            List<String> patterns = rolePermissions.getOrDefault(role, Collections.emptyList());
            for (String pattern : patterns) {
                if (matches(pattern, resource)) return true;
            }
        }
        return false;
    }

    private boolean matches(String pattern, String name) {
        if ("*".equals(pattern)) return true;
        if (pattern.endsWith("*")) return name.startsWith(pattern.substring(0, pattern.length() - 1));
        return pattern.equals(name);
    }
}
