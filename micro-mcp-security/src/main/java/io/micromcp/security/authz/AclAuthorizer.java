package io.micromcp.security.authz;

import io.micromcp.security.Authorizer;
import io.micromcp.security.SecurityContext;

import java.util.List;
import java.util.Map;

/**
 * Direct access-control-list authorizer. Grants access when the principal has a
 * permission matching {@code resource:action} in the ACL.
 */
public class AclAuthorizer implements Authorizer {

    private final Map<String, List<String>> acl;

    public AclAuthorizer(Map<String, List<String>> acl) {
        this.acl = acl;
    }

    @Override
    public boolean authorize(SecurityContext securityContext, String resource, String action) {
        if (securityContext == null || securityContext.getPrincipal() == null) {
            return false;
        }
        List<String> permissions = acl.get(securityContext.getPrincipal());
        if (permissions == null) {
            return false;
        }
        for (String permission : permissions) {
            if (PermissionMatcher.matches(permission, resource, action)) {
                return true;
            }
        }
        return false;
    }
}
