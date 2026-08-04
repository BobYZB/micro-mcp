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

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String X_API_KEY_HEADER = "X-API-Key";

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
        String authorization = getHeaderIgnoreCase(headers, AUTHORIZATION_HEADER);
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring(7).trim();
        }
        String xApiKey = getHeaderIgnoreCase(headers, X_API_KEY_HEADER);
        if (xApiKey != null) {
            return xApiKey.trim();
        }
        return null;
    }

    private String getHeaderIgnoreCase(Map<String, String> headers, String name) {
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(name)) {
                return entry.getValue();
            }
        }
        return null;
    }

    @Override
    public String getType() {
        return "api-key";
    }
}
