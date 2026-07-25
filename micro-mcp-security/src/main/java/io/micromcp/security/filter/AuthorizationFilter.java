package io.micromcp.security.filter;

import io.micromcp.protocol.JsonRpcError;
import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.protocol.JsonRpcResponse;
import io.micromcp.security.Authorizer;
import io.micromcp.security.FilterChain;
import io.micromcp.security.SecurityContext;
import io.micromcp.security.SecurityFilter;
import io.micromcp.transport.MessageContext;

import java.util.Map;

/**
 * Authorizes {@code tools/call} and {@code resources/read} requests.
 */
public class AuthorizationFilter implements SecurityFilter {

    private static final String SECURITY_CONTEXT_KEY = SecurityContext.class.getName();

    private final Authorizer authorizer;

    public AuthorizationFilter(Authorizer authorizer) {
        this.authorizer = authorizer;
    }

    @Override
    public int getOrder() {
        return 200;
    }

    @Override
    public JsonRpcResponse filter(MessageContext context, JsonRpcRequest request, FilterChain chain) {
        String method = request.getMethod();
        String resource = null;
        String action = null;

        if ("tools/call".equals(method)) {
            resource = extractResource(request, "name");
            action = "call";
        } else if ("resources/read".equals(method)) {
            resource = extractResource(request, "uri");
            action = "read";
        }

        if (resource == null) {
            return chain.proceed(context, request);
        }

        SecurityContext securityContext = extractContext(chain);
        if (!authorizer.authorize(securityContext, resource, action)) {
            throw new JsonRpcException(new JsonRpcError(
                    JsonRpcError.AUTHORIZATION_DENIED,
                    "Authorization denied for " + resource + ":" + action));
        }
        return chain.proceed(context, request);
    }

    private SecurityContext extractContext(FilterChain chain) {
        Object value = chain.getAttribute(SECURITY_CONTEXT_KEY);
        return value instanceof SecurityContext ? (SecurityContext) value : SecurityContext.anonymous();
    }

    @SuppressWarnings("unchecked")
    private String extractResource(JsonRpcRequest request, String paramName) {
        Map<String, Object> params = request.getParams();
        if (params == null) {
            return null;
        }
        Object value = params.get(paramName);
        return value != null ? value.toString() : null;
    }
}
