package io.micromcp.security.authz;

import io.micromcp.security.SecurityContext;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AclAuthorizerTest {

    @Test
    public void testAclMatch() {
        Map<String, List<String>> acl = new HashMap<String, List<String>>();
        acl.put("alice", Arrays.asList("users_getById:call"));

        AclAuthorizer authorizer = new AclAuthorizer(acl);
        SecurityContext ctx = new SecurityContext("alice", null, null, 0);

        assertTrue(authorizer.authorize(ctx, "users_getById", "call"));
        assertFalse(authorizer.authorize(ctx, "users_getById", "read"));
    }

    @Test
    public void testUnknownPrincipalDenied() {
        Map<String, List<String>> acl = new HashMap<String, List<String>>();
        acl.put("alice", Arrays.asList("users_getById:call"));

        AclAuthorizer authorizer = new AclAuthorizer(acl);
        SecurityContext ctx = new SecurityContext("bob", null, null, 0);

        assertFalse(authorizer.authorize(ctx, "users_getById", "call"));
    }

    @Test
    public void testAnonymousDenied() {
        AclAuthorizer authorizer = new AclAuthorizer(new HashMap<String, List<String>>());
        assertFalse(authorizer.authorize(SecurityContext.anonymous(), "x", "call"));
    }
}
