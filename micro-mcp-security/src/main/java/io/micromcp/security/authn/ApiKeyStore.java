package io.micromcp.security.authn;

import io.micromcp.security.SecurityContext;

/**
 * Stores API key records.
 */
public interface ApiKeyStore {

    /**
     * Looks up an API key record.
     *
     * @return the record, or null if the key is unknown
     */
    ApiKeyRecord lookup(String apiKey);
}
