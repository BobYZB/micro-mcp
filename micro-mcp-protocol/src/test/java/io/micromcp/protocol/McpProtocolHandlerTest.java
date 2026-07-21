package io.micromcp.protocol;

import io.micromcp.core.DefaultMcpRegistry;
import io.micromcp.core.InvocationContext;
import io.micromcp.core.JsonSchema;
import io.micromcp.core.McpRegistry;
import io.micromcp.core.PromptArgument;
import io.micromcp.core.PromptDefinition;
import io.micromcp.core.PromptMessage;
import io.micromcp.core.PromptResult;
import io.micromcp.core.ResourceContent;
import io.micromcp.core.ResourceDefinition;
import io.micromcp.core.ResourceTemplateDefinition;
import io.micromcp.core.ToolDefinition;
import io.micromcp.core.ToolResult;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;

/**
 * Tests for McpProtocolHandler — JSON-RPC routing and 8 built-in MCP handlers.
 */
public class McpProtocolHandlerTest {

    private McpRegistry registry;
    private McpProtocolHandler handler;

    @Before
    public void setUp() {
        registry = new DefaultMcpRegistry();
        handler = new McpProtocolHandler(registry);
        initialize(handler);
    }

    // --- Routing: unknown method ---

    @Test
    public void testUnknownMethodReturnsMethodNotFoundError() {
        JsonRpcRequest request = buildRequest(1, "unknown/method", null);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.METHOD_NOT_FOUND, response.getError().getCode());
    }

    @Test
    public void testUnknownMethodResponsePreservesId() {
        JsonRpcRequest request = buildRequest(99, "no/such/method", null);

        JsonRpcResponse response = handler.handleRequest(request);

        assertEquals(99, response.getId());
    }

    @Test
    public void testResponseIdMatchesRequestIdForAllMethods() {
        JsonRpcRequest request = buildRequest("req-42", "ping", null);

        JsonRpcResponse response = handler.handleRequest(request);

        assertEquals("req-42", response.getId());
    }

    // --- Custom handler registration ---

    @Test
    public void testRegisterCustomHandlerAndDispatch() {
        handler.registerHandler("custom/hello", new MethodHandler() {
            @Override
            public Object handle(Map<String, Object> params) throws JsonRpcException {
                return "hello";
            }
        });
        JsonRpcRequest request = buildRequest(1, "custom/hello", null);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNull(response.getError());
        assertEquals("hello", response.getResult());
    }

    @Test
    public void testCustomHandlerThrowingJsonRpcExceptionReturnsError() {
        handler.registerHandler("custom/fail", new MethodHandler() {
            @Override
            public Object handle(Map<String, Object> params) throws JsonRpcException {
                throw new JsonRpcException(
                        new JsonRpcError(JsonRpcError.INVALID_PARAMS, "bad param"));
            }
        });
        JsonRpcRequest request = buildRequest(1, "custom/fail", null);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_PARAMS, response.getError().getCode());
    }

    @Test
    public void testCustomHandlerOverridesBuiltIn() {
        // Registering a custom handler for "ping" should override the default
        handler.registerHandler("ping", new MethodHandler() {
            @Override
            public Object handle(Map<String, Object> params) throws JsonRpcException {
                return "custom-pong";
            }
        });
        JsonRpcRequest request = buildRequest(1, "ping", null);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNull(response.getError());
        assertEquals("custom-pong", response.getResult());
    }

    // --- ping handler ---

    @Test
    public void testPingReturnsSuccessResponse() {
        JsonRpcRequest request = buildRequest(1, "ping", null);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNull(response.getError());
        assertNotNull(response.getResult());
    }

    // --- initialize handler ---

    @Test
    public void testInitializeReturnsProtocolVersion() {
        JsonRpcRequest request = buildRequest(1, "initialize", null);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNull(response.getError());
        assertNotNull(response.getResult());
        Object result = response.getResult();
        assertTrue(result instanceof Map);
        Map<?, ?> resultMap = (Map<?, ?>) result;
        assertTrue(resultMap.containsKey("protocolVersion"));
        assertNotNull(resultMap.get("protocolVersion"));
    }

    @Test
    public void testInitializeReturnsCapabilities() {
        JsonRpcRequest request = buildRequest(1, "initialize", null);

        JsonRpcResponse response = handler.handleRequest(request);

        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        assertTrue(resultMap.containsKey("capabilities"));
        assertNotNull(resultMap.get("capabilities"));
    }

    @Test
    public void testInitializeAdvertisesResourceSubscriptions() {
        JsonRpcRequest request = buildRequest(1, "initialize", null);

        JsonRpcResponse response = handler.handleRequest(request);

        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        Map<?, ?> capabilities = (Map<?, ?>) resultMap.get("capabilities");
        Map<?, ?> resources = (Map<?, ?>) capabilities.get("resources");
        assertEquals(Boolean.TRUE, resources.get("subscribe"));
    }

    @Test
    public void testInitializeAdvertisesListChangedNotifications() {
        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "initialize", null));

        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        Map<?, ?> capabilities = (Map<?, ?>) resultMap.get("capabilities");
        assertEquals(Boolean.TRUE, ((Map<?, ?>) capabilities.get("tools")).get("listChanged"));
        assertEquals(Boolean.TRUE, ((Map<?, ?>) capabilities.get("resources")).get("listChanged"));
        assertEquals(Boolean.TRUE, ((Map<?, ?>) capabilities.get("prompts")).get("listChanged"));
    }

    @Test
    public void testInitializeReturnsServerInfo() {
        JsonRpcRequest request = buildRequest(1, "initialize", null);

        JsonRpcResponse response = handler.handleRequest(request);

        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        assertTrue(resultMap.containsKey("serverInfo"));
    }

    @Test
    public void testInitializeNegotiatesKnownProtocolVersion() {
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("protocolVersion", "2024-11-05");
        JsonRpcRequest request = buildRequest(1, "initialize", params);

        JsonRpcResponse response = handler.handleRequest(request);

        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        assertEquals("2024-11-05", resultMap.get("protocolVersion"));
    }

    @Test
    public void testInitializeReturnsConfiguredServerInfo() {
        McpProtocolHandler configured = new McpProtocolHandler(registry, "custom-server", "9.9.9");

        JsonRpcResponse response = configured.handleRequest(buildRequest(1, "initialize", null));

        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        Map<?, ?> serverInfo = (Map<?, ?>) resultMap.get("serverInfo");
        assertEquals("custom-server", serverInfo.get("name"));
        assertEquals("9.9.9", serverInfo.get("version"));
    }

    @Test
    public void testToolsListBeforeInitializeReturnsInvalidRequest() {
        McpProtocolHandler fresh = new McpProtocolHandler(registry);

        JsonRpcResponse response = fresh.handleRequest(buildRequest(1, "tools/list", null));

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_REQUEST, response.getError().getCode());
    }

    @Test
    public void testToolsListBeforeInitializedNotificationReturnsInvalidRequest() {
        McpProtocolHandler fresh = new McpProtocolHandler(registry);
        fresh.handleRequest(buildRequest(1, "initialize", null));

        JsonRpcResponse response = fresh.handleRequest(buildRequest(2, "tools/list", null));

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_REQUEST, response.getError().getCode());
    }

    @Test
    public void testInitializedNotificationEnablesOperationalMethods() {
        McpProtocolHandler fresh = new McpProtocolHandler(registry);
        fresh.handleRequest(buildRequest(1, "initialize", null));
        fresh.handleRequest(buildRequest(null, "notifications/initialized", null));

        JsonRpcResponse response = fresh.handleRequest(buildRequest(2, "tools/list", null));

        assertNull(response.getError());
    }

    @Test
    public void testNotificationReturnsNoResponse() {
        McpProtocolHandler fresh = new McpProtocolHandler(registry);
        JsonRpcResponse initialize = fresh.handleRequest(buildRequest(1, "initialize", null));

        JsonRpcResponse notificationResponse =
                fresh.handleRequest(buildRequest(null, "notifications/initialized", null));

        assertNull(initialize.getError());
        assertNull(notificationResponse);
    }

    @Test
    public void testBatchHandlingReturnsResponsesAndFiltersNotifications() {
        List<JsonRpcRequest> requests = new java.util.ArrayList<JsonRpcRequest>();
        requests.add(buildRequest(1, "ping", null));
        requests.add(buildRequest(null, "ping", null));
        requests.add(buildRequest(2, "tools/list", null));

        List<JsonRpcResponse> responses = handler.handleBatch(requests);

        assertEquals(2, responses.size());
        assertEquals(1, responses.get(0).getId());
        assertEquals(2, responses.get(1).getId());
    }

    // --- tools/list handler ---

    @Test
    public void testToolsListReturnsEmptyWhenNoToolsRegistered() {
        JsonRpcRequest request = buildRequest(1, "tools/list", null);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNull(response.getError());
        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        assertTrue(resultMap.containsKey("tools"));
        List<?> tools = (List<?>) resultMap.get("tools");
        assertTrue(tools.isEmpty());
    }

    @Test
    public void testToolsListReturnsRegisteredTool() {
        ToolDefinition tool = ToolDefinition.builder()
                .name("calculator")
                .description("A calculator tool")
                .invoker((args, ctx) -> ToolResult.text("42"))
                .build();
        registry.registerTool(tool);

        JsonRpcRequest request = buildRequest(1, "tools/list", null);
        JsonRpcResponse response = handler.handleRequest(request);

        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        List<?> tools = (List<?>) resultMap.get("tools");
        assertEquals(1, tools.size());
        Map<?, ?> toolEntry = (Map<?, ?>) tools.get(0);
        assertEquals("calculator", toolEntry.get("name"));
    }

    @Test
    public void testToolsListIncludesDescriptionAndInputSchema() {
        ToolDefinition tool = ToolDefinition.builder()
                .name("echo")
                .description("Echoes input back")
                .invoker((args, ctx) -> ToolResult.text("echo"))
                .build();
        registry.registerTool(tool);

        JsonRpcRequest request = buildRequest(1, "tools/list", null);
        JsonRpcResponse response = handler.handleRequest(request);

        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        List<?> tools = (List<?>) resultMap.get("tools");
        Map<?, ?> toolEntry = (Map<?, ?>) tools.get(0);
        assertEquals("Echoes input back", toolEntry.get("description"));
        assertTrue(toolEntry.containsKey("inputSchema"));
    }

    @Test
    public void testToolsListSerializesCompleteInputSchema() {
        JsonSchema schema = JsonSchema.object()
                .property("status", JsonSchema.enumOf(Arrays.asList("new", "done"), "Status")
                        .withDefaultValue("new"))
                .property("ids", JsonSchema.array(JsonSchema.integer("ID"), "IDs"))
                .required("status")
                .build();
        ToolDefinition tool = ToolDefinition.builder()
                .name("search")
                .description("Search")
                .inputSchema(schema)
                .invoker((args, ctx) -> ToolResult.text("ok"))
                .build();
        registry.registerTool(tool);

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "tools/list", null));

        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        List<?> tools = (List<?>) resultMap.get("tools");
        Map<?, ?> toolEntry = (Map<?, ?>) tools.get(0);
        Map<?, ?> inputSchema = (Map<?, ?>) toolEntry.get("inputSchema");
        Map<?, ?> properties = (Map<?, ?>) inputSchema.get("properties");
        Map<?, ?> status = (Map<?, ?>) properties.get("status");
        Map<?, ?> ids = (Map<?, ?>) properties.get("ids");
        assertEquals("object", inputSchema.get("type"));
        assertEquals(Arrays.asList("status"), inputSchema.get("required"));
        assertEquals(Arrays.asList("new", "done"), status.get("enum"));
        assertEquals("new", status.get("default"));
        assertEquals("array", ids.get("type"));
        assertEquals("integer", ((Map<?, ?>) ids.get("items")).get("type"));
    }

    // --- tools/call handler ---

    @Test
    public void testToolsCallInvokesRegisteredTool() {
        registry.registerTool(ToolDefinition.builder()
                .name("greeter")
                .description("Greets someone")
                .invoker((args, ctx) -> ToolResult.text("Hello, World!"))
                .build());

        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "greeter");
        params.put("arguments", Collections.emptyMap());
        JsonRpcRequest request = buildRequest(1, "tools/call", params);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNull(response.getError());
        assertNotNull(response.getResult());
        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        assertTrue(resultMap.containsKey("content"));
    }

    @Test
    public void testToolsCallPassesArgumentsToInvoker() {
        final String[] receivedArg = {null};
        registry.registerTool(ToolDefinition.builder()
                .name("echo")
                .description("Echo")
                .invoker((args, ctx) -> {
                    receivedArg[0] = (String) args.get("message");
                    return ToolResult.text(receivedArg[0]);
                })
                .build());

        Map<String, Object> arguments = new HashMap<String, Object>();
        arguments.put("message", "hello");
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "echo");
        params.put("arguments", arguments);
        JsonRpcRequest request = buildRequest(1, "tools/call", params);

        handler.handleRequest(request);

        assertEquals("hello", receivedArg[0]);
    }

    @Test
    public void testToolsCallRejectsMissingRequiredArgumentBeforeInvocation() {
        final boolean[] invoked = {false};
        registry.registerTool(ToolDefinition.builder()
                .name("requires_message")
                .description("Requires message")
                .inputSchema(JsonSchema.object()
                        .property("message", JsonSchema.string("Message"))
                        .required("message")
                        .build())
                .invoker((args, ctx) -> {
                    invoked[0] = true;
                    return ToolResult.text("unexpected");
                })
                .build());

        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "requires_message");
        params.put("arguments", Collections.emptyMap());

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "tools/call", params));

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_PARAMS, response.getError().getCode());
        assertFalse(invoked[0]);
    }

    @Test
    public void testToolsCallAppliesDefaultArgumentsBeforeInvocation() {
        final Object[] receivedStatus = {null};
        registry.registerTool(ToolDefinition.builder()
                .name("default_status")
                .description("Default status")
                .inputSchema(JsonSchema.object()
                        .property("status", JsonSchema.string("Status").withDefaultValue("new"))
                        .build())
                .invoker((args, ctx) -> {
                    receivedStatus[0] = args.get("status");
                    return ToolResult.text("ok");
                })
                .build());

        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "default_status");
        params.put("arguments", Collections.emptyMap());

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "tools/call", params));

        assertNull(response.getError());
        assertEquals("new", receivedStatus[0]);
    }

    @Test
    public void testToolsCallRejectsWrongArgumentTypeBeforeInvocation() {
        final boolean[] invoked = {false};
        Map<String, Object> arguments = new HashMap<String, Object>();
        arguments.put("count", "not-a-number");
        registry.registerTool(ToolDefinition.builder()
                .name("typed")
                .description("Typed")
                .inputSchema(JsonSchema.object()
                        .property("count", JsonSchema.integer("Count"))
                        .build())
                .invoker((args, ctx) -> {
                    invoked[0] = true;
                    return ToolResult.text("unexpected");
                })
                .build());

        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "typed");
        params.put("arguments", arguments);

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "tools/call", params));

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_PARAMS, response.getError().getCode());
        assertFalse(invoked[0]);
    }

    @Test
    public void testToolsCallRejectsEnumMismatchBeforeInvocation() {
        Map<String, Object> arguments = new HashMap<String, Object>();
        arguments.put("status", "bad");
        registry.registerTool(ToolDefinition.builder()
                .name("enum_tool")
                .description("Enum")
                .inputSchema(JsonSchema.object()
                        .property("status", JsonSchema.enumOf(Arrays.asList("new", "done"), "Status"))
                        .build())
                .invoker((args, ctx) -> ToolResult.text("unexpected"))
                .build());

        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "enum_tool");
        params.put("arguments", arguments);

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "tools/call", params));

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_PARAMS, response.getError().getCode());
    }

    @Test
    public void testToolsCallWithUnknownToolNameReturnsError() {
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "non_existent_tool");
        params.put("arguments", Collections.emptyMap());
        JsonRpcRequest request = buildRequest(1, "tools/call", params);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNotNull(response.getError());
    }

    @Test
    public void testToolsCallWithMissingNameParamReturnsInvalidParamsError() {
        Map<String, Object> params = new HashMap<String, Object>();
        // "name" key missing
        params.put("arguments", Collections.emptyMap());
        JsonRpcRequest request = buildRequest(1, "tools/call", params);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_PARAMS, response.getError().getCode());
    }

    @Test
    public void testToolsCallErrorResultIsNotResponseError() {
        // When a tool returns ToolResult.error(), it should still be a success response
        // with isError=true in the content — NOT a JSON-RPC error response.
        registry.registerTool(ToolDefinition.builder()
                .name("failing_tool")
                .description("Always fails")
                .invoker((args, ctx) -> ToolResult.error("Something went wrong"))
                .build());

        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "failing_tool");
        params.put("arguments", Collections.emptyMap());
        JsonRpcRequest request = buildRequest(1, "tools/call", params);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNull(response.getError());
        assertNotNull(response.getResult());
        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        assertEquals(Boolean.TRUE, resultMap.get("isError"));
    }

    @Test
    public void testToolsCallSerializesStructuredContent() {
        Map<String, Object> structured = new HashMap<String, Object>();
        structured.put("statusCode", 200);
        structured.put("contentType", "application/json");
        registry.registerTool(ToolDefinition.builder()
                .name("structured")
                .description("Structured")
                .invoker((args, ctx) -> ToolResult.of(
                        Collections.singletonList(io.micromcp.core.ContentItem.text("{\"ok\":true}", "application/json")),
                        false,
                        structured))
                .build());

        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "structured");
        params.put("arguments", Collections.emptyMap());

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "tools/call", params));

        assertNull(response.getError());
        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        Map<?, ?> structuredContent = (Map<?, ?>) resultMap.get("structuredContent");
        List<?> content = (List<?>) resultMap.get("content");
        Map<?, ?> firstContent = (Map<?, ?>) content.get(0);
        assertEquals(200, structuredContent.get("statusCode"));
        assertEquals("application/json", firstContent.get("mimeType"));
    }

    // --- resources/list handler ---

    @Test
    public void testResourcesListReturnsEmptyWhenNoneRegistered() {
        JsonRpcRequest request = buildRequest(1, "resources/list", null);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNull(response.getError());
        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        assertTrue(resultMap.containsKey("resources"));
        List<?> resources = (List<?>) resultMap.get("resources");
        assertTrue(resources.isEmpty());
    }

    @Test
    public void testResourcesListReturnsRegisteredResource() {
        registry.registerResource(ResourceDefinition.builder()
                .uri("file:///config.json")
                .name("App Config")
                .reader(uri -> ResourceContent.text(uri, "{}"))
                .build());

        JsonRpcRequest request = buildRequest(1, "resources/list", null);
        JsonRpcResponse response = handler.handleRequest(request);

        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        List<?> resources = (List<?>) resultMap.get("resources");
        assertEquals(1, resources.size());
        Map<?, ?> entry = (Map<?, ?>) resources.get(0);
        assertEquals("file:///config.json", entry.get("uri"));
        assertEquals("App Config", entry.get("name"));
    }

    @Test
    public void testResourceTemplatesListReturnsRegisteredTemplate() {
        registry.registerResourceTemplate(ResourceTemplateDefinition.builder()
                .uriTemplate("file:///{path}")
                .name("File")
                .description("File template")
                .mimeType("text/plain")
                .build());

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "resources/templates/list", null));

        assertNull(response.getError());
        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        List<?> templates = (List<?>) resultMap.get("resourceTemplates");
        assertEquals(1, templates.size());
        Map<?, ?> entry = (Map<?, ?>) templates.get(0);
        assertEquals("file:///{path}", entry.get("uriTemplate"));
        assertEquals("File", entry.get("name"));
        assertEquals("text/plain", entry.get("mimeType"));
    }

    // --- resources/read handler ---

    @Test
    public void testResourcesReadReturnsContent() {
        registry.registerResource(ResourceDefinition.builder()
                .uri("file:///hello.txt")
                .name("Hello")
                .reader(uri -> ResourceContent.text(uri, "Hello, MCP!"))
                .build());

        Map<String, Object> params = new HashMap<String, Object>();
        params.put("uri", "file:///hello.txt");
        JsonRpcRequest request = buildRequest(1, "resources/read", params);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNull(response.getError());
        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        assertTrue(resultMap.containsKey("contents"));
    }

    @Test
    public void testResourcesReadWithUnknownUriReturnsError() {
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("uri", "file:///nonexistent.txt");
        JsonRpcRequest request = buildRequest(1, "resources/read", params);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNotNull(response.getError());
    }

    @Test
    public void testResourcesReadWithMissingUriParamReturnsInvalidParams() {
        Map<String, Object> params = new HashMap<String, Object>();
        // "uri" key missing
        JsonRpcRequest request = buildRequest(1, "resources/read", params);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_PARAMS, response.getError().getCode());
    }

    @Test
    public void testResourcesSubscribeAcceptsRegisteredResource() {
        registry.registerResource(ResourceDefinition.builder()
                .uri("file:///config.json")
                .name("Config")
                .reader(uri -> ResourceContent.text(uri, "{}"))
                .build());
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("uri", "file:///config.json");

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "resources/subscribe", params));

        assertNull(response.getError());
        assertNotNull(response.getResult());
    }

    @Test
    public void testResourcesSubscribeAcceptsTemplateMatchedUri() {
        registry.registerResourceTemplate(ResourceTemplateDefinition.builder()
                .uriTemplate("file:///{path}")
                .name("File")
                .build());
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("uri", "file:///dynamic/config.json");

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "resources/subscribe", params));

        assertNull(response.getError());
    }

    @Test
    public void testResourcesSubscribeRejectsUnknownUri() {
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("uri", "file:///missing.json");

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "resources/subscribe", params));

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_PARAMS, response.getError().getCode());
    }

    @Test
    public void testResourcesUnsubscribeReturnsSuccess() {
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("uri", "file:///anything.json");

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "resources/unsubscribe", params));

        assertNull(response.getError());
    }

    // --- prompts/list handler ---

    @Test
    public void testPromptsListReturnsEmptyWhenNoneRegistered() {
        JsonRpcRequest request = buildRequest(1, "prompts/list", null);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNull(response.getError());
        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        assertTrue(resultMap.containsKey("prompts"));
        List<?> prompts = (List<?>) resultMap.get("prompts");
        assertTrue(prompts.isEmpty());
    }

    @Test
    public void testPromptsListReturnsRegisteredPrompt() {
        registry.registerPrompt(PromptDefinition.builder()
                .name("greet")
                .description("A greeting prompt")
                .renderer(args -> PromptResult.of(
                        "Greet",
                        Collections.singletonList(
                                PromptMessage.user(
                                        io.micromcp.core.ContentItem.text("Hello!")))))
                .build());

        JsonRpcRequest request = buildRequest(1, "prompts/list", null);
        JsonRpcResponse response = handler.handleRequest(request);

        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        List<?> prompts = (List<?>) resultMap.get("prompts");
        assertEquals(1, prompts.size());
        Map<?, ?> entry = (Map<?, ?>) prompts.get(0);
        assertEquals("greet", entry.get("name"));
    }

    @Test
    public void testPromptsListIncludesArguments() {
        registry.registerPrompt(PromptDefinition.builder()
                .name("greet")
                .description("A greeting prompt")
                .arguments(Collections.singletonList(PromptArgument.builder()
                        .name("name")
                        .description("Name")
                        .required(true)
                        .build()))
                .renderer(args -> PromptResult.of("Greet", Collections.singletonList(
                        PromptMessage.user(io.micromcp.core.ContentItem.text("Hello")))))
                .build());

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "prompts/list", null));

        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        List<?> prompts = (List<?>) resultMap.get("prompts");
        Map<?, ?> entry = (Map<?, ?>) prompts.get(0);
        List<?> arguments = (List<?>) entry.get("arguments");
        Map<?, ?> argument = (Map<?, ?>) arguments.get(0);
        assertEquals("name", argument.get("name"));
        assertEquals(Boolean.TRUE, argument.get("required"));
    }

    // --- prompts/get handler ---

    @Test
    public void testPromptsGetReturnsPromptResult() {
        registry.registerPrompt(PromptDefinition.builder()
                .name("greet")
                .description("Greet someone")
                .renderer(args -> PromptResult.of(
                        "Greet",
                        Collections.singletonList(
                                PromptMessage.user(
                                        io.micromcp.core.ContentItem.text("Hello!")))))
                .build());

        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "greet");
        params.put("arguments", Collections.emptyMap());
        JsonRpcRequest request = buildRequest(1, "prompts/get", params);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNull(response.getError());
        Map<?, ?> resultMap = (Map<?, ?>) response.getResult();
        assertTrue(resultMap.containsKey("messages"));
    }

    @Test
    public void testPromptsGetValidatesRequiredArguments() {
        registry.registerPrompt(PromptDefinition.builder()
                .name("greet")
                .description("Greet someone")
                .arguments(Collections.singletonList(PromptArgument.builder()
                        .name("name")
                        .required(true)
                        .build()))
                .renderer(args -> PromptResult.of("Greet", Collections.singletonList(
                        PromptMessage.user(io.micromcp.core.ContentItem.text("Hello")))))
                .build());

        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "greet");
        params.put("arguments", Collections.emptyMap());

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "prompts/get", params));

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_PARAMS, response.getError().getCode());
    }

    @Test
    public void testPromptsGetConvertsArgumentValuesToStrings() {
        final String[] received = {null};
        registry.registerPrompt(PromptDefinition.builder()
                .name("repeat")
                .description("Repeat")
                .arguments(Collections.singletonList(PromptArgument.builder()
                        .name("count")
                        .required(true)
                        .build()))
                .renderer(args -> {
                    received[0] = args.get("count");
                    return PromptResult.of("Repeat", Collections.singletonList(
                            PromptMessage.user(io.micromcp.core.ContentItem.text(received[0]))));
                })
                .build());

        Map<String, Object> arguments = new HashMap<String, Object>();
        arguments.put("count", 3);
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "repeat");
        params.put("arguments", arguments);

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "prompts/get", params));

        assertNull(response.getError());
        assertEquals("3", received[0]);
    }

    @Test
    public void testPromptsGetRejectsNonObjectArguments() {
        registry.registerPrompt(PromptDefinition.builder()
                .name("greet")
                .description("Greet someone")
                .renderer(args -> PromptResult.of("Greet", Collections.singletonList(
                        PromptMessage.user(io.micromcp.core.ContentItem.text("Hello")))))
                .build());

        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "greet");
        params.put("arguments", "bad");

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "prompts/get", params));

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_PARAMS, response.getError().getCode());
    }

    @Test
    public void testPromptsGetRendererFailureReturnsInvalidParams() {
        registry.registerPrompt(PromptDefinition.builder()
                .name("boom")
                .description("Boom")
                .renderer(args -> {
                    throw new IllegalArgumentException("bad args");
                })
                .build());

        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "boom");
        params.put("arguments", Collections.emptyMap());

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "prompts/get", params));

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_PARAMS, response.getError().getCode());
    }

    @Test
    public void testPromptsGetWithUnknownNameReturnsError() {
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "nonexistent_prompt");
        params.put("arguments", Collections.emptyMap());
        JsonRpcRequest request = buildRequest(1, "prompts/get", params);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNotNull(response.getError());
    }

    @Test
    public void testPromptsGetWithMissingNameParamReturnsInvalidParams() {
        Map<String, Object> params = new HashMap<String, Object>();
        // "name" key missing
        JsonRpcRequest request = buildRequest(1, "prompts/get", params);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_PARAMS, response.getError().getCode());
    }

    // --- list pagination ---

    @Test
    public void testToolsListSupportsPagination() {
        registry.registerTool(ToolDefinition.builder().name("a").description("A").build());
        registry.registerTool(ToolDefinition.builder().name("b").description("B").build());
        registry.registerTool(ToolDefinition.builder().name("c").description("C").build());
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("limit", 2);

        JsonRpcResponse first = handler.handleRequest(buildRequest(1, "tools/list", params));

        Map<?, ?> firstResult = (Map<?, ?>) first.getResult();
        List<?> firstTools = (List<?>) firstResult.get("tools");
        assertEquals(2, firstTools.size());
        assertEquals("2", firstResult.get("nextCursor"));

        Map<String, Object> secondParams = new HashMap<String, Object>();
        secondParams.put("cursor", firstResult.get("nextCursor"));
        secondParams.put("limit", 2);
        JsonRpcResponse second = handler.handleRequest(buildRequest(2, "tools/list", secondParams));

        Map<?, ?> secondResult = (Map<?, ?>) second.getResult();
        List<?> secondTools = (List<?>) secondResult.get("tools");
        assertEquals(1, secondTools.size());
        assertFalse(secondResult.containsKey("nextCursor"));
    }

    @Test
    public void testResourcesListSupportsPagination() {
        registry.registerResource(ResourceDefinition.builder()
                .uri("file:///a")
                .name("A")
                .reader(uri -> ResourceContent.text(uri, "a"))
                .build());
        registry.registerResource(ResourceDefinition.builder()
                .uri("file:///b")
                .name("B")
                .reader(uri -> ResourceContent.text(uri, "b"))
                .build());
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("limit", 1);

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "resources/list", params));

        Map<?, ?> result = (Map<?, ?>) response.getResult();
        assertEquals(1, ((List<?>) result.get("resources")).size());
        assertEquals("1", result.get("nextCursor"));
    }

    @Test
    public void testResourceTemplatesListSupportsPagination() {
        registry.registerResourceTemplate(ResourceTemplateDefinition.builder()
                .uriTemplate("file:///{a}")
                .name("A")
                .build());
        registry.registerResourceTemplate(ResourceTemplateDefinition.builder()
                .uriTemplate("http://{b}")
                .name("B")
                .build());
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("limit", 1);

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "resources/templates/list", params));

        Map<?, ?> result = (Map<?, ?>) response.getResult();
        assertEquals(1, ((List<?>) result.get("resourceTemplates")).size());
        assertEquals("1", result.get("nextCursor"));
    }

    @Test
    public void testPromptsListSupportsPagination() {
        registry.registerPrompt(PromptDefinition.builder()
                .name("a")
                .description("A")
                .renderer(args -> PromptResult.of("A", Collections.singletonList(
                        PromptMessage.user(io.micromcp.core.ContentItem.text("a")))))
                .build());
        registry.registerPrompt(PromptDefinition.builder()
                .name("b")
                .description("B")
                .renderer(args -> PromptResult.of("B", Collections.singletonList(
                        PromptMessage.user(io.micromcp.core.ContentItem.text("b")))))
                .build());
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("limit", 1);

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "prompts/list", params));

        Map<?, ?> result = (Map<?, ?>) response.getResult();
        assertEquals(1, ((List<?>) result.get("prompts")).size());
        assertEquals("1", result.get("nextCursor"));
    }

    @Test
    public void testListRejectsInvalidPaginationParams() {
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("limit", 0);

        JsonRpcResponse response = handler.handleRequest(buildRequest(1, "tools/list", params));

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_PARAMS, response.getError().getCode());
    }

    @Test
    public void testRegistryChangesQueueListChangedNotifications() {
        handler.drainPendingNotifications();

        registry.registerTool(ToolDefinition.builder().name("changed_tool").description("Changed").build());
        registry.registerResource(ResourceDefinition.builder()
                .uri("file:///changed")
                .name("Changed")
                .reader(uri -> ResourceContent.text(uri, "changed"))
                .build());
        registry.registerPrompt(PromptDefinition.builder()
                .name("changed_prompt")
                .description("Changed")
                .renderer(args -> PromptResult.of("Changed", Collections.singletonList(
                        PromptMessage.user(io.micromcp.core.ContentItem.text("changed")))))
                .build());

        List<JsonRpcRequest> notifications = handler.drainPendingNotifications();

        assertEquals(3, notifications.size());
        assertEquals("notifications/tools/list_changed", notifications.get(0).getMethod());
        assertEquals("notifications/resources/list_changed", notifications.get(1).getMethod());
        assertEquals("notifications/prompts/list_changed", notifications.get(2).getMethod());
        assertNull(notifications.get(0).getId());
    }

    // --- Internal error handling ---

    @Test
    public void testHandlerThrowingUnexpectedExceptionReturnsInternalError() {
        handler.registerHandler("boom", new MethodHandler() {
            @Override
            public Object handle(Map<String, Object> params) throws JsonRpcException {
                throw new RuntimeException("unexpected crash");
            }
        });
        JsonRpcRequest request = buildRequest(1, "boom", null);

        JsonRpcResponse response = handler.handleRequest(request);

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INTERNAL_ERROR, response.getError().getCode());
    }

    // --- Null request safeguard ---

    @Test
    public void testNullRequestReturnsInvalidRequestError() {
        JsonRpcResponse response = handler.handleRequest(null);

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_REQUEST, response.getError().getCode());
    }

    // --- Helper ---

    private JsonRpcRequest buildRequest(Object id, String method, Map<String, Object> params) {
        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(id);
        request.setMethod(method);
        request.setParams(params);
        return request;
    }

    private void initialize(McpProtocolHandler handler) {
        handler.handleRequest(buildRequest(1, "initialize", null));
        handler.handleRequest(buildRequest(null, "notifications/initialized", null));
    }
}
