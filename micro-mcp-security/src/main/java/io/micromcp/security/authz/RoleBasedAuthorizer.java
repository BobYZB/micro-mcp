package io.micromcp.security.authz;

import io.micromcp.security.Authorizer;
import io.micromcp.security.SecurityContext;

import java.util.List;
import java.util.Map;

/**
 * Role-based authorizer. Grants access when any of the principal's roles has a
 * permission matching {@code resource:action}. Permissions may contain a trailing
 * {@code *} wildcard (e.g. {@code users_*:call}).
 */
public class RoleBasedAuthorizer implements Authorizer {

    private final Map<String, List<String>> rolePermissions;

    public RoleBasedAuthorizer(Map<String, List<String>> rolePermissions) {
        this.rolePermissions = rolePermissions;
    }

    @Override
    public boolean authorize(SecurityContext securityContext, String resource, String action) {
        if (securityContext == null || securityContext.getPrincipal() == null) {
            return false;
        }
        for (String role : securityContext.getRoles()) {
            List<String> permissions = rolePermissions.get(role);
            if (permissions != null) {
                for (String permission : permissions) {
                    if (PermissionMatcher.matches(permission, resource, action)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
