package io.micromcp.security;

import java.util.Map;

public interface Authenticator {
    SecurityContext authenticate(Map<String, String> headers) throws AuthenticationException;
    String getType();
}
