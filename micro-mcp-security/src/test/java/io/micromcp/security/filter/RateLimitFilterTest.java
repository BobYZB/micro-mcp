package io.micromcp.security.filter;

import io.micromcp.protocol.JsonRpcError;
import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.protocol.JsonRpcResponse;
import io.micromcp.security.FilterChain;
import io.micromcp.security.RateLimitConfig;
import io.micromcp.security.RateLimitKeyStrategy;
import io.micromcp.security.RateLimiter;
import io.micromcp.security.SecurityContext;
import io.micromcp.transport.MessageContext;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class RateLimitFilterTest {

    @Test
    public void testAllowsWhenLimiterPermits() {
        RateLimitFilter filter = new RateLimitFilter(new CountingLimiter(true), config(RateLimitKeyStrategy.BY_SESSION));
        MessageContext ctx = new MessageContext("s1", "{}", null, 0);
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("tools/list");

        JsonRpcResponse response = filter.filter(ctx, request, passThrough());
        assertNull(response);
    }

    @Test
    public void testDeniesWhenLimiterRejects() {
        CountingLimiter limiter = new CountingLimiter(false);
        RateLimitFilter filter = new RateLimitFilter(limiter, config(RateLimitKeyStrategy.BY_SESSION));
        MessageContext ctx = new MessageContext("s1", "{}", null, 0);
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("tools/list");

        try {
            filter.filter(ctx, request, passThrough());
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.RATE_LIMIT_EXCEEDED, e.getError().getCode());
            @SuppressWarnings("unchecked")
            Map<String, Object> data = (Map<String, Object>) e.getError().getData();
            assertNotNull(data);
            assertTrue(data.containsKey("retryAfterMs"));
        }
    }

    @Test
    public void testBySessionKey() {
        CountingLimiter limiter = new CountingLimiter(true);
        RateLimitFilter filter = new RateLimitFilter(limiter, config(RateLimitKeyStrategy.BY_SESSION));
        MessageContext ctx = new MessageContext("session-1", "{}", null, 0);
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("tools/list");

        filter.filter(ctx, request, passThrough());
        assertEquals("session-1", limiter.lastKey);
    }

    @Test
    public void testByUserKey() {
        CountingLimiter limiter = new CountingLimiter(true);
        RateLimitFilter filter = new RateLimitFilter(limiter, config(RateLimitKeyStrategy.BY_USER));
        MessageContext ctx = new MessageContext("session-1", "{}", null, 0);
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("tools/list");

        filter.filter(ctx, request, chainWithContext(new SecurityContext("alice", null, null, 0)));
        assertEquals("alice", limiter.lastKey);
    }

    @Test
    public void testByToolKey() {
        CountingLimiter limiter = new CountingLimiter(true);
        RateLimitFilter filter = new RateLimitFilter(limiter, config(RateLimitKeyStrategy.BY_TOOL));
        MessageContext ctx = new MessageContext("session-1", "{}", null, 0);
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("tools/call");
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "users_getById");
        request.setParams(params);

        filter.filter(ctx, request, passThrough());
        assertEquals("users_getById", limiter.lastKey);
    }

    @Test
    public void testCombinedKey() {
        CountingLimiter limiter = new CountingLimiter(true);
        RateLimitFilter filter = new RateLimitFilter(limiter, config(RateLimitKeyStrategy.COMBINED));
        MessageContext ctx = new MessageContext("session-1", "{}", null, 0);
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("tools/call");
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "users_getById");
        request.setParams(params);

        filter.filter(ctx, request, chainWithContext(new SecurityContext("alice", null, null, 0)));
        assertEquals("alice:users_getById", limiter.lastKey);
    }

    private RateLimitConfig config(RateLimitKeyStrategy strategy) {
        RateLimitConfig c = new RateLimitConfig();
        c.setEnabled(true);
        c.setKeyStrategy(strategy);
        return c;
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

    private static final class CountingLimiter implements RateLimiter {
        String lastKey;
        private final boolean allow;

        CountingLimiter(boolean allow) {
            this.allow = allow;
        }

        @Override
        public boolean tryAcquire(String key) {
            this.lastKey = key;
            return allow;
        }

        @Override
        public long getRetryAfterMs(String key) {
            return 1234;
        }

        @Override
        public void reset(String key) {
        }
    }
}
