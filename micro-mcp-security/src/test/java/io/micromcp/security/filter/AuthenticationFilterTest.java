package io.micromcp.security.filter;

import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.protocol.JsonRpcResponse;
import io.micromcp.security.AuthenticationException;
import io.micromcp.security.Authenticator;
import io.micromcp.security.FilterChain;
import io.micromcp.security.SecurityContext;
import io.micromcp.transport.MessageContext;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class AuthenticationFilterTest {

    @Test
    public void testExemptMethodPasses() {
        AuthenticationFilter filter = new AuthenticationFilter(failingAuthenticator());
        MessageContext ctx = new MessageContext("s", "{}", null, 0);
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("initialize");

        JsonRpcResponse response = filter.filter(ctx, request, passThrough());
        assertNull(response);
    }

    @Test
    public void testAuthenticationSuccessStoresContext() {
        final SecurityContext[] captured = new SecurityContext[1];
        AuthenticationFilter filter = new AuthenticationFilter(new Authenticator() {
            @Override
            public SecurityContext authenticate(MessageContext context) {
                return new SecurityContext("alice", null, null, 0);
            }

            @Override
            public String getType() {
                return "test";
            }
        });
        MessageContext ctx = new MessageContext("s", "{}", null, 0);
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("tools/list");

        final Map<String, Object> attributes = new HashMap<String, Object>();
        FilterChain chain = new FilterChain() {
            @Override
            public JsonRpcResponse proceed(MessageContext context, JsonRpcRequest req) {
                captured[0] = (SecurityContext) attributes.get(SecurityContext.class.getName());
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

        filter.filter(ctx, request, chain);
        assertNotNull(captured[0]);
        assertEquals("alice", captured[0].getPrincipal());
    }

    @Test(expected = JsonRpcException.class)
    public void testAuthenticationFailureThrows() {
        AuthenticationFilter filter = new AuthenticationFilter(failingAuthenticator());
        MessageContext ctx = new MessageContext("s", "{}", null, 0);
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("tools/list");

        filter.filter(ctx, request, passThrough());
    }

    private Authenticator failingAuthenticator() {
        return new Authenticator() {
            @Override
            public SecurityContext authenticate(MessageContext context) throws AuthenticationException {
                throw new AuthenticationException("bad");
            }

            @Override
            public String getType() {
                return "test";
            }
        };
    }

    private FilterChain passThrough() {
        return new FilterChain() {
            @Override
            public JsonRpcResponse proceed(MessageContext context, JsonRpcRequest request) {
                return null;
            }

            @Override
            public Object getAttribute(String name) {
                return null;
            }

            @Override
            public void setAttribute(String name, Object value) {
            }
        };
    }
}
