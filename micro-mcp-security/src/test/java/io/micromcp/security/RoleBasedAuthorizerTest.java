package io.micromcp.security;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class RoleBasedAuthorizerTest {

    private SecurityContext ctx(String... roles) {
        return new SecurityContext("user", Arrays.asList(roles), Collections.emptyMap());
    }

    @Test
    public void testExactMatchAllowed() {
        RoleBasedAuthorizer auth = new RoleBasedAuthorizer();
        auth.addPermission("admin", "users_list");
        assertTrue(auth.authorize(ctx("admin"), "users_list", "call"));
    }

    @Test
    public void testWildcardAllowed() {
        RoleBasedAuthorizer auth = new RoleBasedAuthorizer();
        auth.addPermission("admin", "*");
        assertTrue(auth.authorize(ctx("admin"), "any_tool", "call"));
    }

    @Test
    public void testPrefixWildcardAllowed() {
        RoleBasedAuthorizer auth = new RoleBasedAuthorizer();
        auth.addPermission("user", "users_*");
        assertTrue(auth.authorize(ctx("user"), "users_list", "call"));
        assertTrue(auth.authorize(ctx("user"), "users_create", "call"));
    }

    @Test
    public void testNoMatchDenied() {
        RoleBasedAuthorizer auth = new RoleBasedAuthorizer();
        auth.addPermission("user", "users_list");
        assertFalse(auth.authorize(ctx("user"), "admin_tool", "call"));
    }

    @Test
    public void testWrongRoleDenied() {
        RoleBasedAuthorizer auth = new RoleBasedAuthorizer();
        auth.addPermission("admin", "users_list");
        assertFalse(auth.authorize(ctx("user"), "users_list", "call"));
    }

    @Test
    public void testMultipleRolesAnyMatch() {
        RoleBasedAuthorizer auth = new RoleBasedAuthorizer();
        auth.addPermission("editor", "posts_*");
        assertTrue(auth.authorize(ctx("user", "editor"), "posts_create", "call"));
    }
}
