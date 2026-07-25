package io.micromcp.security.filter;

import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.protocol.JsonRpcResponse;
import io.micromcp.security.Authorizer;
import io.micromcp.security.FilterChain;
import io.micromcp.security.SecurityContext;
import io.micromcp.transport.MessageContext;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class AuthorizationFilterTest {

    @Test
    public void testNonTargetMethodPasses() {
        AuthorizationFilter filter = new AuthorizationFilter(denyAll());
        MessageContext ctx = new MessageContext("s", "{}", null, 0);
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("tools/list");

        JsonRpcResponse response = filter.filter(ctx, request, passThrough());
        assertNull(response);
    }

    @Test
    public void testToolCallAuthorized() {
        final String[] captured = new String[2];
        AuthorizationFilter filter = new AuthorizationFilter(new Authorizer() {
            @Override
            public boolean authorize(SecurityContext context, String resource, String action) {
                captured[0] = resource;
                captured[1] = action;
                return true;
            }

        });

        MessageContext ctx = new MessageContext("s", "{}", null, 0);
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("tools/call");
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "users_getById");
        request.setParams(params);

        filter.filter(ctx, request, chainWithContext(new SecurityContext("alice", null, null, 0)));
        assertEquals("users_getById", captured[0]);
        assertEquals("call", captured[1]);
    }

    @Test(expected = JsonRpcException.class)
    public void testToolCallDenied() {
        AuthorizationFilter filter = new AuthorizationFilter(denyAll());
        MessageContext ctx = new MessageContext("s", "{}", null, 0);
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("tools/call");
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "users_getById");
        request.setParams(params);

        filter.filter(ctx, request, chainWithContext(new SecurityContext("alice", new HashSet<String>(Arrays.asList("user")), null, 0)));
    }

    @Test
    public void testMissingContextIsAnonymous() {
        final SecurityContext[] captured = new SecurityContext[1];
        AuthorizationFilter filter = new AuthorizationFilter(new Authorizer() {
            @Override
            public boolean authorize(SecurityContext context, String resource, String action) {
                captured[0] = context;
                return false;
            }

        });

        MessageContext ctx = new MessageContext("s", "{}", null, 0);
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("tools/call");
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "x");
        request.setParams(params);

        try {
            filter.filter(ctx, request, passThrough());
        } catch (JsonRpcException ignored) {
        }
        assertNull(captured[0].getPrincipal());
    }

    private Authorizer denyAll() {
        return new Authorizer() {
            @Override
            public boolean authorize(SecurityContext context, String resource, String action) {
                return false;
            }
        };
    }

    private FilterChain passThrough() {
        return chainWithContext(null);
    }

    private FilterChain chainWithContext(final SecurityContext context) {
        final Map<String, Object> attributes = new HashMap<String, Object>();
        if (context != null) {
            attributes.put(SecurityContext.class.getName(), context);
        }
        return new FilterChain() {
            @Override
            public JsonRpcResponse proceed(MessageContext ctx, JsonRpcRequest req) {
                return null;
            }

            @Override
            public Object getAttribute(String name) {
                return attributes.get(name);
            }

            @Override
            public void setAttribute(String name, Object value) {
                attributes.put(name, value);
            }
        };
    }
}
