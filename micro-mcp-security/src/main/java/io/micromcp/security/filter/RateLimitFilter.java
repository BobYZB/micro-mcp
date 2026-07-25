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
import io.micromcp.security.SecurityFilter;
import io.micromcp.transport.MessageContext;

import java.util.Collections;
import java.util.Map;

/**
 * Rate-limits incoming requests.
 */
public class RateLimitFilter implements SecurityFilter {

    private static final String SECURITY_CONTEXT_KEY = SecurityContext.class.getName();

    private final RateLimiter rateLimiter;
    private final RateLimitConfig config;

    public RateLimitFilter(RateLimiter rateLimiter, RateLimitConfig config) {
        this.rateLimiter = rateLimiter;
        this.config = config;
    }

    @Override
    public int getOrder() {
        return 300;
    }

    @Override
    public JsonRpcResponse filter(MessageContext context, JsonRpcRequest request, FilterChain chain) {
        String key = resolveKey(context, request, chain);
        if (!rateLimiter.tryAcquire(key)) {
            long retryAfterMs = rateLimiter.getRetryAfterMs(key);
            Map<String, Long> data = Collections.singletonMap("retryAfterMs", retryAfterMs);
            throw new JsonRpcException(new JsonRpcError(
                    JsonRpcError.RATE_LIMIT_EXCEEDED, "Rate limit exceeded", data));
        }
        return chain.proceed(context, request);
    }

    private String resolveKey(MessageContext context, JsonRpcRequest request, FilterChain chain) {
        RateLimitKeyStrategy strategy = config.getKeyStrategy();
        if (strategy == null) {
            strategy = RateLimitKeyStrategy.BY_SESSION;
        }

        String sessionId = context.getSessionId() != null ? context.getSessionId() : "";

        switch (strategy) {
            case BY_SESSION:
                return sessionId;
            case BY_USER:
                return principal(chain);
            case BY_TOOL:
                return tool(request);
            case COMBINED:
                return principal(chain) + ":" + tool(request);
            default:
                return sessionId;
        }
    }

    private String principal(FilterChain chain) {
        Object value = chain.getAttribute(SECURITY_CONTEXT_KEY);
        if (value instanceof SecurityContext) {
            SecurityContext ctx = (SecurityContext) value;
            if (ctx.getPrincipal() != null) {
                return ctx.getPrincipal();
            }
        }
        return "anonymous";
    }

    @SuppressWarnings("unchecked")
    private String tool(JsonRpcRequest request) {
        Map<String, Object> params = request.getParams();
        if (params != null) {
            Object name = params.get("name");
            if (name != null) {
                return name.toString();
            }
            Object uri = params.get("uri");
            if (uri != null) {
                return uri.toString();
            }
        }
        return request.getMethod() != null ? request.getMethod() : "";
    }
}
