package io.micromcp.security.authn;

import io.micromcp.security.AuthenticationException;
import io.micromcp.security.Authenticator;
import io.micromcp.security.SecurityContext;
import io.micromcp.transport.MessageContext;

import java.util.Map;

/**
 * Authenticates requests via API key, reading either {@code Authorization: Bearer <key>}
 * or {@code X-API-Key: <key>}.
 */
public class ApiKeyAuthenticator implements Authenticator {

    private final ApiKeyStore apiKeyStore;

    public ApiKeyAuthenticator(ApiKeyStore apiKeyStore) {
        this.apiKeyStore = apiKeyStore;
    }

    @Override
    public SecurityContext authenticate(MessageContext context) throws AuthenticationException {
        Map<String, String> headers = context.getHeaders();
        if (headers == null) {
            throw new AuthenticationException("Missing authentication headers");
        }

        String apiKey = extractApiKey(headers);
        if (apiKey == null || apiKey.isEmpty()) {
            throw new AuthenticationException("Missing API key");
        }

        ApiKeyRecord record = apiKeyStore.lookup(apiKey);
        if (record == null) {
            throw new AuthenticationException("Invalid API key");
        }

        return new SecurityContext(record.getPrincipal(), record.getRoles(), null,
                System.currentTimeMillis());
    }

    private String extractApiKey(Map<String, String> headers) {
        String authorization = headers.get("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring(7).trim();
        }
        String xApiKey = headers.get("X-API-Key");
        if (xApiKey != null) {
            return xApiKey.trim();
        }
        return null;
    }

    @Override
    public String getType() {
        return "api-key";
    }
}
