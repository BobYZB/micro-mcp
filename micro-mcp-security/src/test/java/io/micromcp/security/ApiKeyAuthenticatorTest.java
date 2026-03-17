package io.micromcp.security;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class ApiKeyAuthenticatorTest {

    private ApiKeyStore store() {
        ApiKeyStore store = new ApiKeyStore();
        store.addKey("valid-key", Arrays.asList("admin", "user"));
        return store;
    }

    @Test
    public void testValidKeyAuthenticated() throws Exception {
        ApiKeyAuthenticator auth = new ApiKeyAuthenticator(store());
        Map<String, String> headers = new HashMap<>();
        headers.put("X-API-Key", "valid-key");
        SecurityContext ctx = auth.authenticate(headers);
        assertEquals("valid-key", ctx.getPrincipal());
    }

    @Test
    public void testValidKeyHasRoles() throws Exception {
        ApiKeyAuthenticator auth = new ApiKeyAuthenticator(store());
        Map<String, String> headers = Collections.singletonMap("X-API-Key", "valid-key");
        SecurityContext ctx = auth.authenticate(headers);
        assertTrue(ctx.getRoles().contains("admin"));
        assertTrue(ctx.getRoles().contains("user"));
    }

    @Test(expected = AuthenticationException.class)
    public void testInvalidKeyThrows() throws Exception {
        ApiKeyAuthenticator auth = new ApiKeyAuthenticator(store());
        auth.authenticate(Collections.singletonMap("X-API-Key", "bad-key"));
    }

    @Test(expected = AuthenticationException.class)
    public void testMissingKeyThrows() throws Exception {
        ApiKeyAuthenticator auth = new ApiKeyAuthenticator(store());
        auth.authenticate(Collections.emptyMap());
    }

    @Test
    public void testLowercaseHeaderAccepted() throws Exception {
        ApiKeyAuthenticator auth = new ApiKeyAuthenticator(store());
        SecurityContext ctx = auth.authenticate(Collections.singletonMap("x-api-key", "valid-key"));
        assertNotNull(ctx);
    }

    @Test
    public void testGetType() {
        assertEquals("apikey", new ApiKeyAuthenticator(store()).getType());
    }
}
