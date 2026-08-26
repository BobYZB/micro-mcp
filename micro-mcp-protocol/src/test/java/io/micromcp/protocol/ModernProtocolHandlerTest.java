package io.micromcp.protocol;

import io.micromcp.core.DefaultMcpRegistry;
import io.micromcp.core.McpRegistry;
import io.micromcp.core.ProtocolEra;
import io.micromcp.core.ProtocolVersion;
import io.micromcp.core.ToolDefinition;
import io.micromcp.core.ToolResult;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for the stateless MCP 2026-07-28 (modern) protocol handler.
 */
public class ModernProtocolHandlerTest {

    private McpRegistry registry;
    private ModernProtocolHandler handler;

    @Before
    public void setUp() {
        registry = new DefaultMcpRegistry();
        handler = new ModernProtocolHandler(registry, "modern-server", "2.0.0",
                ProtocolVersion.DEFAULT_MODERN.getValue());
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidAdvertisedProtocolVersionRejected() {
        new ModernProtocolHandler(registry, "modern-server", "2.0.0", "2023-01-01");
    }

    @Test(expected = IllegalArgumentException.class)
    public void unparseableAdvertisedProtocolVersionRejected() {
        new ModernProtocolHandler(registry, "modern-server", "2.0.0", "not-a-version");
    }

    @Test(expected = IllegalArgumentException.class)
    public void legacyAdvertisedProtocolVersionRejected() {
        new ModernProtocolHandler(registry, "modern-server", "2.0.0", "2025-11-25");
    }

    @Test
    public void modernDiscoverReturnsCapabilitiesAndServerInfo() {
        JsonRpcRequest request = buildRequest(1, "server/discover", null);

        JsonRpcResponse response = handler.handleRequest("session-1", request);

        assertNull(response.getError());
        Map<?, ?> result = (Map<?, ?>) response.getResult();
        assertEquals(ProtocolVersion.DEFAULT_MODERN.getValue(), result.get("protocolVersion"));

        Map<?, ?> serverInfo = (Map<?, ?>) result.get("serverInfo");
        assertEquals("modern-server", serverInfo.get("name"));
        assertEquals("2.0.0", serverInfo.get("version"));

        Map<?, ?> capabilities = (Map<?, ?>) result.get("capabilities");
        assertNotNull(capabilities);
        assertTrue(capabilities.containsKey("tools"));
        assertTrue(capabilities.containsKey("resources"));
        assertTrue(capabilities.containsKey("prompts"));
    }

    @Test
    public void modernToolsListAllowedWithoutHandshake() {
        registry.registerTool(ToolDefinition.builder()
                .name("echo")
                .description("Echo")
                .invoker((args, ctx) -> ToolResult.text("ok"))
                .build());

        JsonRpcResponse response = handler.handleRequest("session-1", buildRequest(1, "tools/list", null));

        assertNull(response.getError());
        Map<?, ?> result = (Map<?, ?>) response.getResult();
        List<?> tools = (List<?>) result.get("tools");
        assertEquals(1, tools.size());
    }

    @Test
    public void modernInitializeReturnsMethodNotFound() {
        JsonRpcResponse response = handler.handleRequest("session-1", buildRequest(1, "initialize", null));

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.METHOD_NOT_FOUND, response.getError().getCode());
    }

    @Test
    public void modernInitializedNotificationReturnsMethodNotFound() {
        JsonRpcResponse response = handler.handleRequest("session-1",
                buildRequest(null, "notifications/initialized", null));

        assertNull(response);
    }

    @Test
    public void modernToolsCallInvokesTool() {
        registry.registerTool(ToolDefinition.builder()
                .name("greeter")
                .description("Greeter")
                .invoker((args, ctx) -> ToolResult.text("Hello"))
                .build());

        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "greeter");
        params.put("arguments", Collections.emptyMap());
        JsonRpcResponse response = handler.handleRequest("session-1", buildRequest(1, "tools/call", params));

        assertNull(response.getError());
        Map<?, ?> result = (Map<?, ?>) response.getResult();
        assertTrue(result.containsKey("content"));
    }

    @Test
    public void modernBatchWorksWithoutHandshake() {
        List<JsonRpcRequest> batch = new java.util.ArrayList<JsonRpcRequest>();
        batch.add(buildRequest(1, "server/discover", null));
        batch.add(buildRequest(null, "ping", null));
        batch.add(buildRequest(2, "unknown/method", null));

        List<JsonRpcResponse> responses = handler.handleBatch("session-1", batch);

        assertEquals(2, responses.size());
        assertEquals(1, responses.get(0).getId());
        assertNull(responses.get(0).getError());
        assertEquals(2, responses.get(1).getId());
        assertEquals(JsonRpcError.METHOD_NOT_FOUND, responses.get(1).getError().getCode());
    }

    @Test
    public void modernEndSessionIsNoOp() {
        handler.endSession("session-1");
        // Must not throw and must not affect subsequent calls.
        JsonRpcResponse response = handler.handleRequest("session-1", buildRequest(1, "ping", null));
        assertNull(response.getError());
    }

    @Test
    public void modernDrainPendingNotificationsReturnsEmpty() {
        assertTrue(handler.drainPendingNotifications().isEmpty());
    }

    @Test
    public void modernResourcesAndPromptsAvailable() {
        registry.registerResource(io.micromcp.core.ResourceDefinition.builder()
                .uri("file:///config.json")
                .name("Config")
                .reader(uri -> io.micromcp.core.ResourceContent.text(uri, "{}"))
                .build());
        registry.registerPrompt(io.micromcp.core.PromptDefinition.builder()
                .name("welcome")
                .description("Welcome")
                .renderer(args -> io.micromcp.core.PromptResult.of("Welcome",
                        Collections.singletonList(io.micromcp.core.PromptMessage.user(
                                io.micromcp.core.ContentItem.text("Hi")))))
                .build());

        JsonRpcResponse resources = handler.handleRequest("session-1", buildRequest(1, "resources/list", null));
        JsonRpcResponse prompts = handler.handleRequest("session-1", buildRequest(2, "prompts/list", null));

        assertNull(resources.getError());
        assertNull(prompts.getError());
        assertTrue(((Map<?, ?>) resources.getResult()).containsKey("resources"));
        assertTrue(((Map<?, ?>) prompts.getResult()).containsKey("prompts"));
    }

    private JsonRpcRequest buildRequest(Object id, String method, Map<String, Object> params) {
        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(id);
        request.setMethod(method);
        request.setParams(params);
        return request;
    }
}
