package io.micromcp.security;

/**
 * Checked exception thrown by {@link Authenticator} when authentication fails.
 */
public class AuthenticationException extends Exception {

    public AuthenticationException(String message) {
        super(message);
    }
}
