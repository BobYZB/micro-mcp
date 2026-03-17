package io.micromcp.security;

public interface Authorizer {
    boolean authorize(SecurityContext ctx, String resource, String action);
}
