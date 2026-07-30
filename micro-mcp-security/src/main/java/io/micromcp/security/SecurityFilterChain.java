package io.micromcp.security;

import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.protocol.JsonRpcResponse;
import io.micromcp.transport.MessageContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ordered chain of {@link SecurityFilter}s that terminates in a {@link RequestHandler}.
 */
public final class SecurityFilterChain {

    private final List<SecurityFilter> filters;
    private final RequestHandler terminalHandler;

    public SecurityFilterChain(List<SecurityFilter> filters, RequestHandler terminalHandler) {
        List<SecurityFilter> sorted = new ArrayList<SecurityFilter>(filters);
        Collections.sort(sorted, new Comparator<SecurityFilter>() {
            @Override
            public int compare(SecurityFilter a, SecurityFilter b) {
                return Integer.compare(a.getOrder(), b.getOrder());
            }
        });
        this.filters = Collections.unmodifiableList(sorted);
        this.terminalHandler = terminalHandler;
    }

    public List<SecurityFilter> getFilters() {
        return filters;
    }

    /**
     * Processes a request through the chain.
     *
     * @return the JSON-RPC response, or null for notifications / dropped errors
     */
    public JsonRpcResponse process(MessageContext context, JsonRpcRequest request) {
        Map<String, Object> attributes = new HashMap<String, Object>();
        Invocation invocation = new Invocation(0, context, request, attributes);
        try {
            return invocation.proceed(context, request);
        } catch (JsonRpcException e) {
            if (request.getId() == null) {
                return null;
            }
            JsonRpcResponse response = new JsonRpcResponse();
            response.setId(request.getId());
            response.setError(e.getError());
            return response;
        }
    }

    private final class Invocation implements FilterChain {

        private final int index;
        private final MessageContext context;
        private final JsonRpcRequest request;
        private final Map<String, Object> attributes;

        Invocation(int index, MessageContext context, JsonRpcRequest request,
                   Map<String, Object> attributes) {
            this.index = index;
            this.context = context;
            this.request = request;
            this.attributes = attributes;
        }

        @Override
        public JsonRpcResponse proceed(MessageContext ctx, JsonRpcRequest req) {
            if (index < filters.size()) {
                return filters.get(index).filter(ctx, req,
                        new Invocation(index + 1, ctx, req, attributes));
            }
            return terminalHandler.handle(ctx, req);
        }

        @Override
        public Object getAttribute(String name) {
            return attributes.get(name);
        }

        @Override
        public void setAttribute(String name, Object value) {
            attributes.put(name, value);
        }
    }
}
