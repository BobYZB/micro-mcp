package io.micromcp.security;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class AclAuthorizerTest {

    private SecurityContext ctx(String principal) {
        return new SecurityContext(principal, Collections.emptyList(), Collections.emptyMap());
    }

    @Test
    public void testAllowedToolPermitted() {
        AclAuthorizer auth = new AclAuthorizer();
        auth.allow("alice", "users_list");
        assertTrue(auth.authorize(ctx("alice"), "users_list", "call"));
    }

    @Test
    public void testNotAllowedToolDenied() {
        AclAuthorizer auth = new AclAuthorizer();
        auth.allow("alice", "users_list");
        assertFalse(auth.authorize(ctx("alice"), "admin_tool", "call"));
    }

    @Test
    public void testWildcardAllowsAll() {
        AclAuthorizer auth = new AclAuthorizer();
        auth.allow("admin", "*");
        assertTrue(auth.authorize(ctx("admin"), "any_tool", "call"));
    }

    @Test
    public void testUnknownPrincipalDenied() {
        AclAuthorizer auth = new AclAuthorizer();
        auth.allow("alice", "users_list");
        assertFalse(auth.authorize(ctx("bob"), "users_list", "call"));
    }

    @Test
    public void testMultipleToolsAllowed() {
        AclAuthorizer auth = new AclAuthorizer();
        auth.allow("alice", "users_list");
        auth.allow("alice", "users_create");
        assertTrue(auth.authorize(ctx("alice"), "users_list", "call"));
        assertTrue(auth.authorize(ctx("alice"), "users_create", "call"));
        assertFalse(auth.authorize(ctx("alice"), "users_delete", "call"));
    }
}
