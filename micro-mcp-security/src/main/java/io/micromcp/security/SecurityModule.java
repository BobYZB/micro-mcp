package io.micromcp.security;

import io.micromcp.security.authn.ApiKeyAuthenticator;
import io.micromcp.security.authn.ApiKeyRecord;
import io.micromcp.security.authn.InMemoryApiKeyStore;
import io.micromcp.security.authz.AclAuthorizer;
import io.micromcp.security.authz.RoleBasedAuthorizer;
import io.micromcp.security.filter.AuthenticationFilter;
import io.micromcp.security.filter.AuthorizationFilter;
import io.micromcp.security.filter.RateLimitFilter;
import io.micromcp.security.ratelimit.FixedWindowRateLimiter;
import io.micromcp.transport.SecurityConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Factory that assembles a {@link SecurityFilterChain} from transport-level
 * {@link SecurityConfig}.
 */
public final class SecurityModule {

    private SecurityModule() {
    }

    /**
     * Builds a {@link SecurityFilterChain} from the given config and terminal handler.
     * Returns {@code null} when the master security switch is disabled and no
     * authenticator/authorizer/rate-limiter is configured.
     */
    public static SecurityFilterChain fromConfig(SecurityConfig config, RequestHandler terminalHandler) {
        if (config == null || !config.isEnabled()) {
            return null;
        }

        List<SecurityFilter> filters = new ArrayList<SecurityFilter>();

        Authenticator authenticator = createAuthenticator(config);
        if (authenticator != null) {
            filters.add(new AuthenticationFilter(authenticator));
        }

        Authorizer authorizer = createAuthorizer(config);
        if (authorizer != null) {
            filters.add(new AuthorizationFilter(authorizer));
        }

        if (config.isRateLimitEnabled()) {
            RateLimitConfig rateLimitConfig = new RateLimitConfig();
            rateLimitConfig.setEnabled(true);
            rateLimitConfig.setMaxRequests(config.getRateLimitMaxRequests());
            rateLimitConfig.setWindowMs(config.getRateLimitWindowMs());
            rateLimitConfig.setKeyStrategy(parseKeyStrategy(config.getRateLimitKeyStrategy()));
            RateLimiter rateLimiter = new FixedWindowRateLimiter(rateLimitConfig);
            filters.add(new RateLimitFilter(rateLimiter, rateLimitConfig));
        }

        if (filters.isEmpty()) {
            return null;
        }
        return new SecurityFilterChain(filters, terminalHandler);
    }

    private static Authenticator createAuthenticator(SecurityConfig config) {
        Map<String, String> apiKeys = config.getApiKeys();
        if (apiKeys == null || apiKeys.isEmpty()) {
            return null;
        }
        InMemoryApiKeyStore store = new InMemoryApiKeyStore();
        for (Map.Entry<String, String> entry : apiKeys.entrySet()) {
            String principal = entry.getValue() != null ? entry.getValue() : entry.getKey();
            store.put(entry.getKey(), new ApiKeyRecord(principal, config.getUserRoles().get(principal)));
        }
        return new ApiKeyAuthenticator(store);
    }

    private static Authorizer createAuthorizer(SecurityConfig config) {
        Map<String, List<String>> rolePermissions = config.getRolePermissions();
        Map<String, List<String>> acl = config.getAcl();
        if ((rolePermissions == null || rolePermissions.isEmpty())
                && (acl == null || acl.isEmpty())) {
            return null;
        }
        RoleBasedAuthorizer roleBased = null;
        if (rolePermissions != null && !rolePermissions.isEmpty()) {
            roleBased = new RoleBasedAuthorizer(rolePermissions);
        }
        AclAuthorizer aclBased = null;
        if (acl != null && !acl.isEmpty()) {
            aclBased = new AclAuthorizer(acl);
        }
        if (roleBased != null && aclBased != null) {
            return new CompositeAuthorizer(roleBased, aclBased);
        }
        return roleBased != null ? roleBased : aclBased;
    }

    private static RateLimitKeyStrategy parseKeyStrategy(String value) {
        if (value == null) {
            return RateLimitKeyStrategy.BY_SESSION;
        }
        try {
            return RateLimitKeyStrategy.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return RateLimitKeyStrategy.BY_SESSION;
        }
    }

    /**
     * Authorizer that grants access if any delegate authorizer grants access.
     */
    private static final class CompositeAuthorizer implements Authorizer {

        private final Authorizer[] delegates;

        CompositeAuthorizer(Authorizer... delegates) {
            this.delegates = delegates;
        }

        @Override
        public boolean authorize(SecurityContext securityContext, String resource, String action) {
            for (Authorizer delegate : delegates) {
                if (delegate.authorize(securityContext, resource, action)) {
                    return true;
                }
            }
            return false;
        }
    }
}
