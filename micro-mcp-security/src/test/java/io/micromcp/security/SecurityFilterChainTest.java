package io.micromcp.security;

import io.micromcp.protocol.JsonRpcError;
import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.protocol.JsonRpcResponse;
import io.micromcp.transport.MessageContext;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SecurityFilterChainTest {

    @Test
    public void testFiltersRunInOrder() {
        final List<Integer> order = new ArrayList<Integer>();
        SecurityFilter first = new SecurityFilter() {
            @Override
            public int getOrder() {
                return 100;
            }

            @Override
            public JsonRpcResponse filter(MessageContext context, JsonRpcRequest request, FilterChain chain) {
                order.add(1);
                return chain.proceed(context, request);
            }
        };
        SecurityFilter second = new SecurityFilter() {
            @Override
            public int getOrder() {
                return 200;
            }

            @Override
            public JsonRpcResponse filter(MessageContext context, JsonRpcRequest request, FilterChain chain) {
                order.add(2);
                return chain.proceed(context, request);
            }
        };
        RequestHandler terminal = new RequestHandler() {
            @Override
            public JsonRpcResponse handle(JsonRpcRequest request) {
                order.add(3);
                JsonRpcResponse response = new JsonRpcResponse();
                response.setId(request.getId());
                response.setResult(Collections.singletonMap("ok", true));
                return response;
            }
        };

        SecurityFilterChain chain = new SecurityFilterChain(Arrays.asList(second, first), terminal);
        JsonRpcResponse response = chain.process(context(), request(1, "ping"));

        assertEquals(Arrays.asList(1, 2, 3), order);
        assertNotNull(response);
        assertEquals(1, response.getId());
    }

    @Test
    public void testJsonRpcExceptionBecomesErrorResponse() {
        SecurityFilter failingFilter = new SecurityFilter() {
            @Override
            public int getOrder() {
                return 100;
            }

            @Override
            public JsonRpcResponse filter(MessageContext context, JsonRpcRequest request, FilterChain chain) {
                throw new JsonRpcException(new JsonRpcError(
                        JsonRpcError.AUTHENTICATION_FAILED, "nope"));
            }
        };
        SecurityFilterChain chain = new SecurityFilterChain(
                Collections.singletonList(failingFilter),
                new RequestHandler() {
                    @Override
                    public JsonRpcResponse handle(JsonRpcRequest request) {
                        return null;
                    }
                });

        JsonRpcResponse response = chain.process(context(), request(7, "tools/list"));

        assertNotNull(response);
        assertEquals(7, response.getId());
        assertNotNull(response.getError());
        assertEquals(JsonRpcError.AUTHENTICATION_FAILED, response.getError().getCode());
    }

    @Test
    public void testNotificationFailureReturnsNull() {
        SecurityFilter failingFilter = new SecurityFilter() {
            @Override
            public int getOrder() {
                return 100;
            }

            @Override
            public JsonRpcResponse filter(MessageContext context, JsonRpcRequest request, FilterChain chain) {
                throw new JsonRpcException(new JsonRpcError(
                        JsonRpcError.AUTHENTICATION_FAILED, "nope"));
            }
        };
        SecurityFilterChain chain = new SecurityFilterChain(
                Collections.singletonList(failingFilter),
                new RequestHandler() {
                    @Override
                    public JsonRpcResponse handle(JsonRpcRequest request) {
                        return null;
                    }
                });

        JsonRpcRequest notification = new JsonRpcRequest();
        notification.setMethod("notifications/initialized");

        assertNull(chain.process(context(), notification));
    }

    @Test
    public void testAttributeBagSharedAcrossFilters() {
        final String key = "shared";
        SecurityFilter writer = new SecurityFilter() {
            @Override
            public int getOrder() {
                return 100;
            }

            @Override
            public JsonRpcResponse filter(MessageContext context, JsonRpcRequest request, FilterChain chain) {
                chain.setAttribute(key, "value");
                return chain.proceed(context, request);
            }
        };
        final boolean[] read = new boolean[1];
        SecurityFilter reader = new SecurityFilter() {
            @Override
            public int getOrder() {
                return 200;
            }

            @Override
            public JsonRpcResponse filter(MessageContext context, JsonRpcRequest request, FilterChain chain) {
                read[0] = "value".equals(chain.getAttribute(key));
                return chain.proceed(context, request);
            }
        };
        SecurityFilterChain chain = new SecurityFilterChain(
                Arrays.asList(writer, reader),
                new RequestHandler() {
                    @Override
                    public JsonRpcResponse handle(JsonRpcRequest request) {
                        return null;
                    }
                });

        chain.process(context(), request(1, "ping"));
        assertTrue(read[0]);
    }

    @Test
    public void testTerminalHandlerReceivesMessageContext() {
        final MessageContext[] captured = new MessageContext[1];
        RequestHandler terminal = new RequestHandler() {
            @Override
            public JsonRpcResponse handle(JsonRpcRequest request) {
                return null;
            }

            @Override
            public JsonRpcResponse handle(MessageContext context, JsonRpcRequest request) {
                captured[0] = context;
                JsonRpcResponse response = new JsonRpcResponse();
                response.setId(request.getId());
                response.setResult(Collections.singletonMap("ok", true));
                return response;
            }
        };
        SecurityFilterChain chain = new SecurityFilterChain(
                Collections.<SecurityFilter>emptyList(), terminal);

        MessageContext ctx = new MessageContext("terminal-session", "{}", null, System.currentTimeMillis());
        JsonRpcResponse response = chain.process(ctx, request(5, "ping"));

        assertNotNull(response);
        assertNotNull(captured[0]);
        assertEquals("terminal-session", captured[0].getSessionId());
        assertEquals(5, response.getId());
    }

    private MessageContext context() {
        return new MessageContext("session", "{}", null, System.currentTimeMillis());
    }

    private JsonRpcRequest request(Object id, String method) {
        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(id);
        request.setMethod(method);
        return request;
    }
}
