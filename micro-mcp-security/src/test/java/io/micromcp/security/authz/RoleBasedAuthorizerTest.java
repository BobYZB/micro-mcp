package io.micromcp.security.authz;

import io.micromcp.security.SecurityContext;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RoleBasedAuthorizerTest {

    @Test
    public void testExactMatch() {
        Map<String, List<String>> rolePermissions = new HashMap<String, List<String>>();
        rolePermissions.put("user", Arrays.asList("users_getById:call"));

        RoleBasedAuthorizer authorizer = new RoleBasedAuthorizer(rolePermissions);
        SecurityContext ctx = new SecurityContext("alice", new HashSet<String>(Arrays.asList("user")), null, 0);

        assertTrue(authorizer.authorize(ctx, "users_getById", "call"));
        assertFalse(authorizer.authorize(ctx, "users_getById", "read"));
        assertFalse(authorizer.authorize(ctx, "other", "call"));
    }

    @Test
    public void testWildcard() {
        Map<String, List<String>> rolePermissions = new HashMap<String, List<String>>();
        rolePermissions.put("admin", Arrays.asList("users_*:call", "*:*"));

        RoleBasedAuthorizer authorizer = new RoleBasedAuthorizer(rolePermissions);
        SecurityContext ctx = new SecurityContext("bob", new HashSet<String>(Arrays.asList("admin")), null, 0);

        assertTrue(authorizer.authorize(ctx, "users_getById", "call"));
        assertTrue(authorizer.authorize(ctx, "anything", "read"));
    }

    @Test
    public void testAnonymousDenied() {
        RoleBasedAuthorizer authorizer = new RoleBasedAuthorizer(
                new HashMap<String, List<String>>());
        assertFalse(authorizer.authorize(SecurityContext.anonymous(), "x", "call"));
    }

    @Test
    public void testEmptyPermissionsDeny() {
        RoleBasedAuthorizer authorizer = new RoleBasedAuthorizer(
                new HashMap<String, List<String>>());
        SecurityContext ctx = new SecurityContext("alice", new HashSet<String>(Arrays.asList("user")), null, 0);
        assertFalse(authorizer.authorize(ctx, "x", "call"));
    }
}
