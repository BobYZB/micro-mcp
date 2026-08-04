package io.micromcp.security.authn;

import io.micromcp.security.AuthenticationException;
import io.micromcp.security.SecurityContext;
import io.micromcp.transport.MessageContext;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class ApiKeyAuthenticatorTest {

    @Test
    public void testBearerTokenAuthenticates() throws Exception {
        InMemoryApiKeyStore store = new InMemoryApiKeyStore();
        store.put("secret", new ApiKeyRecord("alice", Arrays.asList("user")));

        ApiKeyAuthenticator auth = new ApiKeyAuthenticator(store);
        MessageContext ctx = contextWithHeader("Authorization", "Bearer secret");

        SecurityContext result = auth.authenticate(ctx);

        assertEquals("alice", result.getPrincipal());
        assertTrue(result.getRoles().contains("user"));
    }

    @Test
    public void testXApiKeyAuthenticates() throws Exception {
        InMemoryApiKeyStore store = new InMemoryApiKeyStore();
        store.put("key-1", new ApiKeyRecord("bob", null));

        ApiKeyAuthenticator auth = new ApiKeyAuthenticator(store);
        MessageContext ctx = contextWithHeader("X-API-Key", "key-1");

        SecurityContext result = auth.authenticate(ctx);

        assertEquals("bob", result.getPrincipal());
    }

    @Test
    public void testLowercaseAuthorizationHeaderAuthenticates() throws Exception {
        InMemoryApiKeyStore store = new InMemoryApiKeyStore();
        store.put("secret", new ApiKeyRecord("alice", Arrays.asList("user")));

        ApiKeyAuthenticator auth = new ApiKeyAuthenticator(store);
        MessageContext ctx = contextWithHeader("authorization", "Bearer secret");

        SecurityContext result = auth.authenticate(ctx);

        assertEquals("alice", result.getPrincipal());
    }

    @Test
    public void testMixedCaseXApiKeyHeaderAuthenticates() throws Exception {
        InMemoryApiKeyStore store = new InMemoryApiKeyStore();
        store.put("key-1", new ApiKeyRecord("bob", null));

        ApiKeyAuthenticator auth = new ApiKeyAuthenticator(store);
        MessageContext ctx = contextWithHeader("X-Api-Key", "key-1");

        SecurityContext result = auth.authenticate(ctx);

        assertEquals("bob", result.getPrincipal());
    }

    @Test
    public void testMissingKeyFails() throws Exception {
        InMemoryApiKeyStore store = new InMemoryApiKeyStore();
        ApiKeyAuthenticator auth = new ApiKeyAuthenticator(store);

        try {
            auth.authenticate(contextWithHeader("Authorization", "Bearer unknown"));
            fail("Expected AuthenticationException");
        } catch (AuthenticationException e) {
            assertNotNull(e.getMessage());
        }
    }

    @Test
    public void testNullHeadersFail() throws Exception {
        InMemoryApiKeyStore store = new InMemoryApiKeyStore();
        ApiKeyAuthenticator auth = new ApiKeyAuthenticator(store);

        try {
            auth.authenticate(new MessageContext("s", "{}", null, 0));
            fail("Expected AuthenticationException");
        } catch (AuthenticationException e) {
            assertNotNull(e.getMessage());
        }
    }

    private MessageContext contextWithHeader(String name, String value) {
        Map<String, String> headers = new HashMap<String, String>();
        headers.put(name, value);
        return new MessageContext("s", "{}", headers, 0);
    }
}
