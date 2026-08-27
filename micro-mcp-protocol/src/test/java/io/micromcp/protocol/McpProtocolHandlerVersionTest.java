package io.micromcp.protocol;

import io.micromcp.core.DefaultMcpRegistry;
import io.micromcp.core.McpRegistry;
import io.micromcp.core.ToolDefinition;
import io.micromcp.core.ToolResult;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for {@link McpProtocolHandler} version negotiation.
 */
public class McpProtocolHandlerVersionTest {

    private McpRegistry registry;
    private McpProtocolHandler handler;

    @Before
    public void setUp() {
        registry = new DefaultMcpRegistry();
        handler = new McpProtocolHandler(registry, "test-server", "1.0.0");
    }

    @Test
    public void negotiate20251125ReturnsSameVersion() {
        JsonRpcResponse response = handler.handleRequest("session-1", initializeRequest("2025-11-25"));

        assertNull(response.getError());
        Map<?, ?> result = (Map<?, ?>) response.getResult();
        assertEquals("2025-11-25", result.get("protocolVersion"));
    }

    @Test
    public void negotiate20250618ReturnsSameVersion() {
        JsonRpcResponse response = handler.handleRequest("session-1", initializeRequest("2025-06-18"));

        assertNull(response.getError());
        Map<?, ?> result = (Map<?, ?>) response.getResult();
        assertEquals("2025-06-18", result.get("protocolVersion"));
    }

    @Test
    public void negotiate20241105ReturnsSameVersion() {
        JsonRpcResponse response = handler.handleRequest("session-1", initializeRequest("2024-11-05"));

        assertNull(response.getError());
        Map<?, ?> result = (Map<?, ?>) response.getResult();
        assertEquals("2024-11-05", result.get("protocolVersion"));
    }

    @Test
    public void unsupportedProtocolVersionReturnsError() {
        JsonRpcResponse response = handler.handleRequest("session-1", initializeRequest("2023-01-01"));

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.VERSION_NOT_SUPPORTED, response.getError().getCode());
    }

    @Test
    public void unparseableProtocolVersionReturnsError() {
        JsonRpcResponse response = handler.handleRequest("session-1", initializeRequest("not-a-version"));

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.VERSION_NOT_SUPPORTED, response.getError().getCode());
    }

    @Test
    public void operationalMethodsBlockedUntilHandshakeComplete() {
        registry.registerTool(ToolDefinition.builder()
                .name("echo")
                .description("Echo")
                .invoker((args, ctx) -> ToolResult.text("ok"))
                .build());

        JsonRpcResponse blocked = handler.handleRequest("session-1", buildRequest(2, "tools/list", null));
        assertNotNull(blocked.getError());
        assertEquals(JsonRpcError.INVALID_REQUEST, blocked.getError().getCode());

        completeHandshake("session-1", "2025-11-25");

        JsonRpcResponse allowed = handler.handleRequest("session-1", buildRequest(3, "tools/list", null));
        assertNull(allowed.getError());
        assertTrue(((Map<?, ?>) allowed.getResult()).containsKey("tools"));
    }

    private void completeHandshake(String sessionId, String version) {
        JsonRpcResponse init = handler.handleRequest(sessionId, initializeRequest(version));
        assertNull(init.getError());
        JsonRpcResponse initialized = handler.handleRequest(sessionId, initializedNotification());
        assertNull(initialized);
    }

    private JsonRpcRequest initializeRequest(String protocolVersion) {
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("protocolVersion", protocolVersion);
        params.put("capabilities", Collections.emptyMap());
        Map<String, Object> clientInfo = new HashMap<String, Object>();
        clientInfo.put("name", "test");
        clientInfo.put("version", "1.0.0");
        params.put("clientInfo", clientInfo);
        return buildRequest(1, "initialize", params);
    }

    private JsonRpcRequest initializedNotification() {
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("notifications/initialized");
        return request;
    }

    private JsonRpcRequest buildRequest(Object id, String method, Map<String, Object> params) {
        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(id);
        request.setMethod(method);
        request.setParams(params);
        return request;
    }
}
