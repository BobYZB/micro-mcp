package io.micromcp.security.authn;

import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory {@link ApiKeyStore}.
 */
public class InMemoryApiKeyStore implements ApiKeyStore {

    private final ConcurrentHashMap<String, ApiKeyRecord> records =
            new ConcurrentHashMap<String, ApiKeyRecord>();

    public void put(String apiKey, ApiKeyRecord record) {
        records.put(apiKey, record);
    }

    @Override
    public ApiKeyRecord lookup(String apiKey) {
        return records.get(apiKey);
    }
}
