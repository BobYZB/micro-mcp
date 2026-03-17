package io.micromcp.adapter.rest;

import io.micromcp.adapter.ParameterDescriptor;
import io.micromcp.adapter.RequestBodyDescriptor;
import io.micromcp.adapter.RestEndpointDescriptor;
import io.micromcp.core.ToolResult;
import org.junit.Test;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;

public class RestToolInvokerTest {

    static class StubHttpClient extends SimpleHttpClient {
        String lastMethod;
        String lastPath;
        String lastBody;
        Map<String, String> lastHeaders;
        String response;

        StubHttpClient(String response) {
            super("http://localhost", 1000, 1000);
            this.response = response;
        }

        @Override
        public String execute(String method, String path, Map<String, String> headers, String body) {
            this.lastMethod = method;
            this.lastPath = path;
            this.lastBody = body;
            this.lastHeaders = headers;
            return response;
        }
    }

    static class FailingHttpClient extends SimpleHttpClient {
        FailingHttpClient() { super("http://localhost", 1000, 1000); }

        @Override
        public String execute(String method, String path, Map<String, String> headers, String body) throws IOException {
            throw new IOException("connection refused");
        }
    }

    private RestEndpointDescriptor endpoint(String method, String path) {
        RestEndpointDescriptor d = new RestEndpointDescriptor();
        d.setMethod(method);
        d.setPath(path);
        d.setOperationId("op");
        return d;
    }

    // --- 路径参数替换 ---

    @Test
    public void testSinglePathParameterReplaced() {
        StubHttpClient client = new StubHttpClient("{}");
        RestToolInvoker invoker = new RestToolInvoker(client);
        Map<String, Object> args = new HashMap<>();
        args.put("id", "42");
        invoker.invoke(endpoint("GET", "/users/{id}"), args);
        assertEquals("/users/42", client.lastPath);
    }

    @Test
    public void testMultiplePathParametersReplaced() {
        StubHttpClient client = new StubHttpClient("{}");
        RestToolInvoker invoker = new RestToolInvoker(client);
        Map<String, Object> args = new HashMap<>();
        args.put("org", "acme");
        args.put("repo", "widget");
        invoker.invoke(endpoint("GET", "/orgs/{org}/repos/{repo}"), args);
        assertEquals("/orgs/acme/repos/widget", client.lastPath);
    }

    @Test
    public void testNoPathParametersUnchanged() {
        StubHttpClient client = new StubHttpClient("[]");
        RestToolInvoker invoker = new RestToolInvoker(client);
        invoker.invoke(endpoint("GET", "/users"), new HashMap<>());
        assertEquals("/users", client.lastPath);
    }

    @Test
    public void testPathParameterWithIntegerValue() {
        StubHttpClient client = new StubHttpClient("{}");
        RestToolInvoker invoker = new RestToolInvoker(client);
        Map<String, Object> args = new HashMap<>();
        args.put("id", 99);
        invoker.invoke(endpoint("DELETE", "/items/{id}"), args);
        assertEquals("/items/99", client.lastPath);
    }

    // --- HTTP Method 传递 ---

    @Test
    public void testGetMethodPassed() {
        StubHttpClient client = new StubHttpClient("[]");
        RestToolInvoker invoker = new RestToolInvoker(client);
        invoker.invoke(endpoint("GET", "/users"), new HashMap<>());
        assertEquals("GET", client.lastMethod);
    }

    @Test
    public void testPostMethodPassed() {
        StubHttpClient client = new StubHttpClient("{}");
        RestToolInvoker invoker = new RestToolInvoker(client);
        invoker.invoke(endpoint("POST", "/users"), new HashMap<>());
        assertEquals("POST", client.lastMethod);
    }

    @Test
    public void testPutMethodPassed() {
        StubHttpClient client = new StubHttpClient("{}");
        RestToolInvoker invoker = new RestToolInvoker(client);
        invoker.invoke(endpoint("PUT", "/users/{id}"), new HashMap<>());
        assertEquals("PUT", client.lastMethod);
    }

    @Test
    public void testDeleteMethodPassed() {
        StubHttpClient client = new StubHttpClient("{}");
        RestToolInvoker invoker = new RestToolInvoker(client);
        invoker.invoke(endpoint("DELETE", "/users/{id}"), new HashMap<>());
        assertEquals("DELETE", client.lastMethod);
    }

    @Test
    public void testPatchMethodPassed() {
        StubHttpClient client = new StubHttpClient("{}");
        RestToolInvoker invoker = new RestToolInvoker(client);
        invoker.invoke(endpoint("PATCH", "/users/{id}"), new HashMap<>());
        assertEquals("PATCH", client.lastMethod);
    }

    // --- 请求体构建 ---

    @Test
    public void testNoRequestBodyWhenDescriptorNull() {
        StubHttpClient client = new StubHttpClient("[]");
        RestToolInvoker invoker = new RestToolInvoker(client);
        invoker.invoke(endpoint("GET", "/users"), new HashMap<>());
        assertNull(client.lastBody);
    }

    @Test
    public void testRequestBodyBuiltFromMatchingArgs() {
        StubHttpClient client = new StubHttpClient("{}");
        RestToolInvoker invoker = new RestToolInvoker(client);

        RestEndpointDescriptor ep = endpoint("POST", "/users");
        RequestBodyDescriptor body = new RequestBodyDescriptor();
        Map<String, String> props = new HashMap<>();
        props.put("name", "string");
        props.put("email", "string");
        body.setProperties(props);
        body.setSimple(true);
        ep.setRequestBody(body);

        Map<String, Object> args = new HashMap<>();
        args.put("name", "Alice");
        args.put("email", "alice@example.com");
        invoker.invoke(ep, args);

        assertNotNull(client.lastBody);
        assertTrue(client.lastBody.contains("\"name\""));
        assertTrue(client.lastBody.contains("Alice"));
        assertTrue(client.lastBody.contains("\"email\""));
    }

    @Test
    public void testRequestBodyIgnoresExtraArgs() {
        StubHttpClient client = new StubHttpClient("{}");
        RestToolInvoker invoker = new RestToolInvoker(client);

        RestEndpointDescriptor ep = endpoint("POST", "/users");
        RequestBodyDescriptor body = new RequestBodyDescriptor();
        Map<String, String> props = new HashMap<>();
        props.put("name", "string");
        body.setProperties(props);
        ep.setRequestBody(body);

        Map<String, Object> args = new HashMap<>();
        args.put("name", "Bob");
        args.put("extra_field", "ignored");
        invoker.invoke(ep, args);

        assertTrue(client.lastBody.contains("\"name\""));
        assertFalse(client.lastBody.contains("extra_field"));
    }

    @Test
    public void testRequestBodyWithStringValue() {
        StubHttpClient client = new StubHttpClient("{}");
        RestToolInvoker invoker = new RestToolInvoker(client);

        RestEndpointDescriptor ep = endpoint("POST", "/users");
        RequestBodyDescriptor body = new RequestBodyDescriptor();
        Map<String, String> props = new HashMap<>();
        props.put("name", "string");
        body.setProperties(props);
        ep.setRequestBody(body);

        Map<String, Object> args = new HashMap<>();
        args.put("name", "Charlie");
        invoker.invoke(ep, args);

        assertTrue(client.lastBody.contains("\"Charlie\""));
    }

    // --- 结果处理 ---

    @Test
    public void testSuccessResultNotError() {
        StubHttpClient client = new StubHttpClient("{\"id\":1}");
        RestToolInvoker invoker = new RestToolInvoker(client);
        ToolResult result = invoker.invoke(endpoint("GET", "/users"), new HashMap<>());
        assertFalse(result.isError());
    }

    @Test
    public void testSuccessResultContainsResponseText() {
        StubHttpClient client = new StubHttpClient("{\"id\":1}");
        RestToolInvoker invoker = new RestToolInvoker(client);
        ToolResult result = invoker.invoke(endpoint("GET", "/users"), new HashMap<>());
        assertEquals("{\"id\":1}", result.getContent().get(0).getText());
        assertEquals("text", result.getContent().get(0).getType());
    }

    @Test
    public void testHttpExceptionReturnsErrorResult() {
        RestToolInvoker invoker = new RestToolInvoker(new FailingHttpClient());
        ToolResult result = invoker.invoke(endpoint("GET", "/users"), new HashMap<>());
        assertTrue(result.isError());
        assertTrue(result.getContent().get(0).getText().contains("connection refused"));
    }

    @Test
    public void testErrorResultHasTextContentType() {
        RestToolInvoker invoker = new RestToolInvoker(new FailingHttpClient());
        ToolResult result = invoker.invoke(endpoint("GET", "/users"), new HashMap<>());
        assertEquals("text", result.getContent().get(0).getType());
    }
}
