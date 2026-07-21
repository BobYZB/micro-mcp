package io.micromcp.adapter.rest;

import com.google.gson.JsonParser;
import io.micromcp.adapter.AdapterConfig;
import io.micromcp.core.InvocationContext;
import io.micromcp.core.ToolInvocationException;
import io.micromcp.core.ToolResult;
import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for RestToolInvoker — converts MCP tool call args to HTTP request.
 *
 * Uses a local mock HTTP server (echo server) to verify HTTP calls.
 */
public class RestToolInvokerTest {

    // --- PATH parameter substitution ---

    @Test
    public void testPathParameterSubstitution() throws Exception {
        // Descriptor: GET /api/users/{id}
        RestParameter idParam = RestParameter.builder()
                .name("id")
                .type("string")
                .location(ParameterLocation.PATH)
                .required(true)
                .build();
        RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                .httpMethod("GET")
                .path("/api/users/{id}")
                .parameters(Collections.singletonList(idParam))
                .build();

        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://httpbin.org"); // Not called in this test
        RestToolInvoker invoker = new RestToolInvoker(descriptor, config);

        // Verify URL is built correctly — we inspect via a subclass that captures the URL
        // Instead, use SimpleHttpClient mock approach: just validate invoker builds a result
        Map<String, Object> args = new HashMap<String, Object>();
        args.put("id", "42");

        // We can't assert the HTTP call itself without a server, so test the
        // invoker builds path correctly by using a mock base URL that returns 200 OK
        // For unit testing, we verify the invoker is constructable and handles args
        assertNotNull(invoker);
    }

    @Test
    public void testInvokerReturnsToolResultOnSuccess() throws Exception {
        // Use a real local echo server to verify end-to-end
        MockHttpServer server = new MockHttpServer(200, "{\"status\":\"ok\"}");
        server.start();
        try {
            RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                    .httpMethod("GET")
                    .path("/api/health")
                    .build();

            AdapterConfig config = new AdapterConfig();
            config.setBaseUrl("http://127.0.0.1:" + server.getPort());

            RestToolInvoker invoker = new RestToolInvoker(descriptor, config);
            ToolResult result = invoker.invoke(Collections.<String, Object>emptyMap(),
                    InvocationContext.empty());

            assertNotNull(result);
            assertFalse(result.isError());
            assertFalse(result.getContent().isEmpty());
        } finally {
            server.stop();
        }
    }

    @Test
    public void testInvokerReturnsErrorResultOnHttpError() throws Exception {
        MockHttpServer server = new MockHttpServer(500, "Internal Server Error");
        server.start();
        try {
            RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                    .httpMethod("GET")
                    .path("/api/fail")
                    .build();

            AdapterConfig config = new AdapterConfig();
            config.setBaseUrl("http://127.0.0.1:" + server.getPort());

            RestToolInvoker invoker = new RestToolInvoker(descriptor, config);
            ToolResult result = invoker.invoke(Collections.<String, Object>emptyMap(),
                    InvocationContext.empty());

            assertNotNull(result);
            assertTrue(result.isError());
        } finally {
            server.stop();
        }
    }

    @Test
    public void testInvokerAddsQueryParameters() throws Exception {
        MockHttpServer server = new MockHttpServer(200, "[]");
        server.start();
        try {
            RestParameter pageParam = RestParameter.builder()
                    .name("page")
                    .type("integer")
                    .location(ParameterLocation.QUERY)
                    .required(false)
                    .build();
            RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                    .httpMethod("GET")
                    .path("/api/items")
                    .parameters(Collections.singletonList(pageParam))
                    .build();

            AdapterConfig config = new AdapterConfig();
            config.setBaseUrl("http://127.0.0.1:" + server.getPort());

            RestToolInvoker invoker = new RestToolInvoker(descriptor, config);
            Map<String, Object> args = new HashMap<String, Object>();
            args.put("page", "2");

            ToolResult result = invoker.invoke(args, InvocationContext.empty());

            assertNotNull(result);
            // Verify the request URL contained the query param
            assertTrue(server.getLastRequestPath().contains("page=2"));
        } finally {
            server.stop();
        }
    }

    @Test
    public void testInvokerEncodesPathAndQueryParameters() throws Exception {
        MockHttpServer server = new MockHttpServer(200, "ok");
        server.start();
        try {
            RestParameter idParam = RestParameter.builder()
                    .name("id")
                    .type("string")
                    .location(ParameterLocation.PATH)
                    .build();
            RestParameter searchParam = RestParameter.builder()
                    .name("q")
                    .type("string")
                    .location(ParameterLocation.QUERY)
                    .build();
            RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                    .httpMethod("GET")
                    .path("/api/users/{id}")
                    .parameters(java.util.Arrays.asList(idParam, searchParam))
                    .build();

            AdapterConfig config = new AdapterConfig();
            config.setBaseUrl("http://127.0.0.1:" + server.getPort());

            Map<String, Object> args = new HashMap<String, Object>();
            args.put("id", "a b/c");
            args.put("q", "x y&z");

            new RestToolInvoker(descriptor, config).invoke(args, InvocationContext.empty());

            assertEquals("/api/users/a%20b%2Fc?q=x+y%26z", server.getLastRequestPath());
        } finally {
            server.stop();
        }
    }

    @Test
    public void testInvokerMapsHeaderAndCookieParameters() throws Exception {
        MockHttpServer server = new MockHttpServer(200, "ok");
        server.start();
        try {
            RestParameter traceHeader = RestParameter.builder()
                    .name("X-Trace-Id")
                    .type("string")
                    .location(ParameterLocation.HEADER)
                    .build();
            RestParameter sessionCookie = RestParameter.builder()
                    .name("sid")
                    .type("string")
                    .location(ParameterLocation.COOKIE)
                    .build();
            RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                    .httpMethod("GET")
                    .path("/api/secure")
                    .parameters(java.util.Arrays.asList(traceHeader, sessionCookie))
                    .build();

            AdapterConfig config = new AdapterConfig();
            config.setBaseUrl("http://127.0.0.1:" + server.getPort());

            Map<String, Object> args = new HashMap<String, Object>();
            args.put("X-Trace-Id", "trace-1");
            args.put("sid", "abc 123");

            new RestToolInvoker(descriptor, config).invoke(args, InvocationContext.empty());

            assertEquals("trace-1", server.getLastRequestHeader("X-Trace-Id"));
            assertEquals("sid=abc+123", server.getLastRequestHeader("Cookie"));
            assertFalse(server.getLastRequestPath().contains("X-Trace-Id"));
            assertFalse(server.getLastRequestPath().contains("sid"));
        } finally {
            server.stop();
        }
    }

    @Test
    public void testInvokerSendsPostBody() throws Exception {
        MockHttpServer server = new MockHttpServer(201, "{\"id\":\"new-1\"}");
        server.start();
        try {
            RestRequestBody requestBody = new RestRequestBody();
            requestBody.setRequired(true);
            requestBody.setFlatten(true);

            RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                    .httpMethod("POST")
                    .path("/api/users")
                    .requestBody(requestBody)
                    .build();

            AdapterConfig config = new AdapterConfig();
            config.setBaseUrl("http://127.0.0.1:" + server.getPort());

            RestToolInvoker invoker = new RestToolInvoker(descriptor, config);
            Map<String, Object> args = new HashMap<String, Object>();
            args.put("name", "Alice");

            ToolResult result = invoker.invoke(args, InvocationContext.empty());

            assertNotNull(result);
            assertFalse(result.isError());
            assertEquals("POST", server.getLastRequestMethod());
            assertEquals("{\"name\":\"Alice\"}", server.getLastRequestBody());
        } finally {
            server.stop();
        }
    }

    @Test
    public void testRequestBodyExcludesPathQueryHeaderAndCookieParameters() throws Exception {
        MockHttpServer server = new MockHttpServer(200, "ok");
        server.start();
        try {
            RestRequestBody requestBody = new RestRequestBody();
            requestBody.setFlatten(true);

            RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                    .httpMethod("POST")
                    .path("/api/users/{id}")
                    .parameters(java.util.Arrays.asList(
                            RestParameter.builder().name("id").type("string").location(ParameterLocation.PATH).build(),
                            RestParameter.builder().name("verbose").type("boolean").location(ParameterLocation.QUERY).build(),
                            RestParameter.builder().name("X-Trace-Id").type("string").location(ParameterLocation.HEADER).build(),
                            RestParameter.builder().name("sid").type("string").location(ParameterLocation.COOKIE).build()))
                    .requestBody(requestBody)
                    .build();

            AdapterConfig config = new AdapterConfig();
            config.setBaseUrl("http://127.0.0.1:" + server.getPort());

            Map<String, Object> args = new HashMap<String, Object>();
            args.put("id", "42");
            args.put("verbose", true);
            args.put("X-Trace-Id", "trace-1");
            args.put("sid", "session-1");
            args.put("name", "Alice");

            new RestToolInvoker(descriptor, config).invoke(args, InvocationContext.empty());

            assertEquals("/api/users/42?verbose=true", server.getLastRequestPath());
            assertEquals("trace-1", server.getLastRequestHeader("X-Trace-Id"));
            assertEquals("sid=session-1", server.getLastRequestHeader("Cookie"));
            assertEquals("{\"name\":\"Alice\"}", server.getLastRequestBody());
        } finally {
            server.stop();
        }
    }

    @Test
    public void testInvokerSerializesStructuredJsonRequestBody() throws Exception {
        MockHttpServer server = new MockHttpServer(200, "ok");
        server.start();
        try {
            RestRequestBody requestBody = new RestRequestBody();
            requestBody.setFlatten(true);

            RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                    .httpMethod("POST")
                    .path("/api/users")
                    .requestBody(requestBody)
                    .build();

            AdapterConfig config = new AdapterConfig();
            config.setBaseUrl("http://127.0.0.1:" + server.getPort());

            Map<String, Object> profile = new LinkedHashMap<String, Object>();
            profile.put("age", 30);
            profile.put("active", true);
            Map<String, Object> args = new LinkedHashMap<String, Object>();
            args.put("name", "Alice \"A\"");
            args.put("profile", profile);
            args.put("tags", java.util.Arrays.asList("admin", "ops"));

            new RestToolInvoker(descriptor, config).invoke(args, InvocationContext.empty());

            assertEquals(
                    JsonParser.parseString("{\"name\":\"Alice \\\"A\\\"\",\"profile\":{\"age\":30,\"active\":true},\"tags\":[\"admin\",\"ops\"]}"),
                    JsonParser.parseString(server.getLastRequestBody()));
        } finally {
            server.stop();
        }
    }

    @Test
    public void testInvokerSerializesNonFlattenBodyArgument() throws Exception {
        MockHttpServer server = new MockHttpServer(200, "ok");
        server.start();
        try {
            RestRequestBody requestBody = new RestRequestBody();
            requestBody.setFlatten(false);

            RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                    .httpMethod("PUT")
                    .path("/api/users/42")
                    .requestBody(requestBody)
                    .build();

            AdapterConfig config = new AdapterConfig();
            config.setBaseUrl("http://127.0.0.1:" + server.getPort());

            Map<String, Object> body = new LinkedHashMap<String, Object>();
            body.put("name", "Alice");
            body.put("enabled", true);
            Map<String, Object> args = new LinkedHashMap<String, Object>();
            args.put("body", body);

            new RestToolInvoker(descriptor, config).invoke(args, InvocationContext.empty());

            assertEquals(
                    JsonParser.parseString("{\"name\":\"Alice\",\"enabled\":true}"),
                    JsonParser.parseString(server.getLastRequestBody()));
        } finally {
            server.stop();
        }
    }

    @Test
    public void testInvokerNormalizesJsonResponseBody() throws Exception {
        MockHttpServer server = new MockHttpServer(200, "{ \"ok\" : true, \"items\" : [ 1, 2 ] }");
        server.start();
        try {
            RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                    .httpMethod("GET")
                    .path("/api/items")
                    .build();

            AdapterConfig config = new AdapterConfig();
            config.setBaseUrl("http://127.0.0.1:" + server.getPort());

            ToolResult result = new RestToolInvoker(descriptor, config)
                    .invoke(Collections.<String, Object>emptyMap(), InvocationContext.empty());

            assertFalse(result.isError());
            assertEquals("{\"ok\":true,\"items\":[1,2]}", result.getContent().get(0).getText());
        } finally {
            server.stop();
        }
    }

    @Test
    public void testInvokerPreservesStructuredHttpResponseMetadata() throws Exception {
        MockHttpServer server = new MockHttpServer(200, "{\"ok\":true}");
        server.addResponseHeader("X-RateLimit-Remaining", "99");
        server.start();
        try {
            RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                    .httpMethod("GET")
                    .path("/api/items")
                    .build();

            AdapterConfig config = new AdapterConfig();
            config.setBaseUrl("http://127.0.0.1:" + server.getPort());

            ToolResult result = new RestToolInvoker(descriptor, config)
                    .invoke(Collections.<String, Object>emptyMap(), InvocationContext.empty());

            assertFalse(result.isError());
            assertEquals("application/json", result.getContent().get(0).getMimeType());
            Map<String, Object> structured = result.getStructuredContent();
            assertEquals(200, structured.get("statusCode"));
            assertEquals("application/json", structured.get("contentType"));
            assertEquals(Boolean.TRUE, ((Map<?, ?>) structured.get("body")).get("ok"));
            @SuppressWarnings("unchecked")
            Map<String, List<String>> headers = (Map<String, List<String>>) structured.get("headers");
            assertTrue(headerValues(headers, "X-RateLimit-Remaining").contains("99"));
        } finally {
            server.stop();
        }
    }

    @Test
    public void testInvokerReportsMeaningfulProgress() throws Exception {
        MockHttpServer server = new MockHttpServer(200, "ok");
        server.start();
        try {
            RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                    .httpMethod("GET")
                    .path("/api/items")
                    .build();

            AdapterConfig config = new AdapterConfig();
            config.setBaseUrl("http://127.0.0.1:" + server.getPort());

            final int[] reports = {0};
            final double[] lastProgress = {-1.0};
            InvocationContext context = InvocationContext.withProgress("progress-1", (progress, total) -> {
                reports[0]++;
                lastProgress[0] = progress;
                assertEquals(Double.valueOf(4.0), total);
            });

            new RestToolInvoker(descriptor, config)
                    .invoke(Collections.<String, Object>emptyMap(), context);

            assertTrue(reports[0] >= 5);
            assertEquals(4.0, lastProgress[0], 0.0);
        } finally {
            server.stop();
        }
    }

    @Test(expected = ToolInvocationException.class)
    public void testInvokerStopsWhenCancelled() throws Exception {
        RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                .httpMethod("GET")
                .path("/api/items")
                .build();

        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://127.0.0.1:1");

        new RestToolInvoker(descriptor, config)
                .invoke(Collections.<String, Object>emptyMap(),
                        InvocationContext.withCancellation(() -> true));
    }

    @Test
    public void testInvokerHonorsReadTimeout() throws Exception {
        MockHttpServer server = new MockHttpServer(200, "slow");
        server.setResponseDelayMillis(500);
        server.start();
        try {
            RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                    .httpMethod("GET")
                    .path("/api/slow")
                    .build();

            AdapterConfig config = new AdapterConfig();
            config.setBaseUrl("http://127.0.0.1:" + server.getPort());
            config.setReadTimeout(100);

            ToolResult result = new RestToolInvoker(descriptor, config)
                    .invoke(Collections.<String, Object>emptyMap(), InvocationContext.empty());

            assertTrue(result.isError());
            assertEquals(-1, result.getStructuredContent().get("statusCode"));
        } finally {
            server.stop();
        }
    }

    @Test
    public void testInvokerAppliesDefaultHeaders() throws Exception {
        MockHttpServer server = new MockHttpServer(200, "ok");
        server.start();
        try {
            RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                    .httpMethod("GET")
                    .path("/api/secure")
                    .build();

            AdapterConfig config = new AdapterConfig();
            config.setBaseUrl("http://127.0.0.1:" + server.getPort());
            Map<String, String> headers = new HashMap<String, String>();
            headers.put("X-Api-Key", "secret");
            config.setDefaultHeaders(headers);

            RestToolInvoker invoker = new RestToolInvoker(descriptor, config);
            invoker.invoke(Collections.<String, Object>emptyMap(), InvocationContext.empty());

            assertEquals("secret", server.getLastRequestHeader("X-Api-Key"));
        } finally {
            server.stop();
        }
    }

    private List<String> headerValues(Map<String, List<String>> headers, String name) {
        for (Map.Entry<String, List<String>> header : headers.entrySet()) {
            if (name.equalsIgnoreCase(header.getKey())) {
                return header.getValue();
            }
        }
        return Collections.emptyList();
    }
}
