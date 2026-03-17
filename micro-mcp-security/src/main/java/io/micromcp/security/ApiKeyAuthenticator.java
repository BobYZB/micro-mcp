package io.micromcp.security;

import java.util.*;

public class ApiKeyAuthenticator implements Authenticator {
    private final ApiKeyStore store;

    public ApiKeyAuthenticator(ApiKeyStore store) { this.store = store; }

    @Override
    public SecurityContext authenticate(Map<String, String> headers) throws AuthenticationException {
        String key = headers.get("X-API-Key");
        if (key == null) key = headers.get("x-api-key");
        if (key == null || !store.isValid(key)) {
            throw new AuthenticationException("Invalid or missing API key");
        }
        return new SecurityContext(key, store.getRoles(key), Collections.emptyMap());
    }

    @Override
    public String getType() { return "apikey"; }
}
