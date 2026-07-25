package io.micromcp.security;

import io.micromcp.transport.MessageContext;

/**
 * Authenticates an incoming MCP request, producing a {@link SecurityContext}.
 */
public interface Authenticator {

    /**
     * Authenticates the request described by {@code context}.
     *
     * @return a non-null {@link SecurityContext} on success
     * @throws AuthenticationException if authentication fails
     */
    SecurityContext authenticate(MessageContext context) throws AuthenticationException;

    /**
     * Returns the authentication mechanism type (e.g. "api-key", "jwt").
     */
    String getType();
}
