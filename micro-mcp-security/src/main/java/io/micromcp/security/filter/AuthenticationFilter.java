package io.micromcp.security.filter;

import io.micromcp.protocol.JsonRpcError;
import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.protocol.JsonRpcResponse;
import io.micromcp.security.AuthenticationException;
import io.micromcp.security.Authenticator;
import io.micromcp.security.FilterChain;
import io.micromcp.security.SecurityContext;
import io.micromcp.security.SecurityFilter;
import io.micromcp.transport.MessageContext;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Authenticates incoming requests. Exempts {@code initialize}, {@code notifications/initialized},
 * and {@code ping}.
 */
public class AuthenticationFilter implements SecurityFilter {

    private static final Set<String> EXEMPT_METHODS = Collections.unmodifiableSet(
            new HashSet<String>(Arrays.asList("initialize", "notifications/initialized", "ping")));

    private static final String SECURITY_CONTEXT_KEY = SecurityContext.class.getName();

    private final Authenticator authenticator;

    public AuthenticationFilter(Authenticator authenticator) {
        this.authenticator = authenticator;
    }

    @Override
    public int getOrder() {
        return 100;
    }

    @Override
    public JsonRpcResponse filter(MessageContext context, JsonRpcRequest request, FilterChain chain) {
        if (EXEMPT_METHODS.contains(request.getMethod())) {
            return chain.proceed(context, request);
        }
        try {
            SecurityContext securityContext = authenticator.authenticate(context);
            chain.setAttribute(SECURITY_CONTEXT_KEY, securityContext);
            return chain.proceed(context, request);
        } catch (AuthenticationException e) {
            throw new JsonRpcException(new JsonRpcError(
                    JsonRpcError.AUTHENTICATION_FAILED, "Authentication failed: " + e.getMessage()));
        }
    }
}
