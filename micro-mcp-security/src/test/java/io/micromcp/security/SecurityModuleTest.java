package io.micromcp.security;

import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.protocol.JsonRpcResponse;
import io.micromcp.transport.MessageContext;
import io.micromcp.transport.SecurityConfig;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SecurityModuleTest {

    @Test
    public void testDisabledReturnsNull() {
        SecurityConfig config = new SecurityConfig();
        config.setEnabled(false);
        assertNull(SecurityModule.fromConfig(config, terminal()));
    }

    @Test
    public void testEnabledWithApiKeyReturnsChain() {
        SecurityConfig config = new SecurityConfig();
        config.setEnabled(true);
        Map<String, String> apiKeys = new HashMap<String, String>();
        apiKeys.put("secret", "alice");
        config.setApiKeys(apiKeys);

        SecurityFilterChain chain = SecurityModule.fromConfig(config, terminal());
        assertNotNull(chain);
        assertTrue(chain.getFilters().size() >= 1);
    }

    @Test
    public void testNoFiltersReturnsNull() {
        SecurityConfig config = new SecurityConfig();
        config.setEnabled(true);
        assertNull(SecurityModule.fromConfig(config, terminal()));
    }

    @Test
    public void testCompositeAuthorizerWhenBothRoleAndAclConfigured() {
        SecurityConfig config = new SecurityConfig();
        config.setEnabled(true);
        Map<String, String> apiKeys = new HashMap<String, String>();
        apiKeys.put("secret", "alice");
        config.setApiKeys(apiKeys);

        Map<String, List<String>> rolePermissions = new HashMap<String, List<String>>();
        rolePermissions.put("admin", Arrays.asList("*:*"));
        config.setRolePermissions(rolePermissions);

        Map<String, List<String>> acl = new HashMap<String, List<String>>();
        acl.put("alice", Arrays.asList("users_getById:call"));
        config.setAcl(acl);

        SecurityFilterChain chain = SecurityModule.fromConfig(config, terminal());
        assertNotNull(chain);
        assertTrue(chain.getFilters().size() >= 2);
    }

    @Test
    public void testRateLimitFilterAdded() {
        SecurityConfig config = new SecurityConfig();
        config.setEnabled(true);
        config.setRateLimitEnabled(true);
        config.setRateLimitMaxRequests(10);
        config.setRateLimitWindowMs(60000);
        config.setRateLimitKeyStrategy("BY_SESSION");

        SecurityFilterChain chain = SecurityModule.fromConfig(config, terminal());
        assertNotNull(chain);
        assertTrue(chain.getFilters().size() >= 1);
    }

    private RequestHandler terminal() {
        return new RequestHandler() {
            @Override
            public JsonRpcResponse handle(JsonRpcRequest request) {
                return null;
            }
        };
    }
}
