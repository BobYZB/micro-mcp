package io.micromcp.protocol;

import io.micromcp.core.DefaultMcpRegistry;
import io.micromcp.core.McpRegistry;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests that MCP protocol lifecycle state is isolated per session.
 */
public class McpProtocolSessionTest {

    private static final String SESSION_A = "session-a";
    private static final String SESSION_B = "session-b";

    private McpRegistry registry;

    @Before
    public void setUp() {
        registry = new DefaultMcpRegistry();
    }

    @Test
    public void operationalMethodBeforeInitialize_isRejectedForFreshSession() {
        McpProtocolHandler handler = new McpProtocolHandler(registry);

        JsonRpcResponse response = handler.handleRequest(SESSION_A, buildRequest(1, "tools/list", null));

        assertNotNull(response.getError());
        assertEquals(JsonRpcError.INVALID_REQUEST, response.getError().getCode());
    }

    @Test
    public void initializeAppliesOnlyToThatSession() {
        McpProtocolHandler handler = new McpProtocolHandler(registry);
        initializeSession(handler, SESSION_A);

        JsonRpcResponse other = handler.handleRequest(SESSION_B, buildRequest(2, "tools/list", null));
        assertNotNull(other.getError());
        assertEquals(JsonRpcError.INVALID_REQUEST, other.getError().getCode());

        JsonRpcResponse same = handler.handleRequest(SESSION_A, buildRequest(3, "tools/list", null));
        assertNull(same.getError());
    }

    @Test
    public void fullHandshakeEnablesOperationalMethodsForThatSessionOnly() {
        McpProtocolHandler handler = new McpProtocolHandler(registry);
        initializeSession(handler, SESSION_A);

        JsonRpcResponse ready = handler.handleRequest(SESSION_A, buildRequest(1, "tools/list", null));
        JsonRpcResponse notReady = handler.handleRequest(SESSION_B, buildRequest(2, "tools/list", null));

        assertNull(ready.getError());
        assertNotNull(notReady.getError());
        assertEquals(JsonRpcError.INVALID_REQUEST, notReady.getError().getCode());
    }

    @Test
    public void initializedNotificationBeforeInitialize_doesNotAffectOtherSessions() {
        McpProtocolHandler handler = new McpProtocolHandler(registry);
        initializeSession(handler, SESSION_A);

        // Notification on a fresh session without prior initialize must not advance that session.
        JsonRpcResponse notification = handler.handleRequest(SESSION_B, buildRequest(null, "notifications/initialized", null));
        assertNull(notification);

        JsonRpcResponse stillNotReady = handler.handleRequest(SESSION_B, buildRequest(1, "tools/list", null));
        assertNotNull(stillNotReady.getError());
        assertEquals(JsonRpcError.INVALID_REQUEST, stillNotReady.getError().getCode());
    }

    @Test
    public void negotiatedProtocolVersionIsPerSession() {
        McpProtocolHandler handler = new McpProtocolHandler(registry);

        Map<String, Object> olderParams = new HashMap<String, Object>();
        olderParams.put("protocolVersion", "2024-11-05");
        JsonRpcResponse older = handler.handleRequest(SESSION_A, buildRequest(1, "initialize", olderParams));

        JsonRpcResponse latest = handler.handleRequest(SESSION_B, buildRequest(2, "initialize", null));

        Map<?, ?> olderResult = (Map<?, ?>) older.getResult();
        Map<?, ?> latestResult = (Map<?, ?>) latest.getResult();
        assertEquals("2024-11-05", olderResult.get("protocolVersion"));
        assertEquals(McpProtocolHandler.LATEST_PROTOCOL_VERSION, latestResult.get("protocolVersion"));
    }

    @Test
    public void endSessionResetsLifecycle() {
        McpProtocolHandler handler = new McpProtocolHandler(registry);
        initializeSession(handler, SESSION_A);

        JsonRpcResponse before = handler.handleRequest(SESSION_A, buildRequest(1, "tools/list", null));
        assertNull(before.getError());

        handler.endSession(SESSION_A);

        JsonRpcResponse after = handler.handleRequest(SESSION_A, buildRequest(2, "tools/list", null));
        assertNotNull(after.getError());
        assertEquals(JsonRpcError.INVALID_REQUEST, after.getError().getCode());
    }

    @Test
    public void defaultSessionOverloadRemainsBackwardCompatible() {
        McpProtocolHandler handler = new McpProtocolHandler(registry);
        handler.handleRequest(buildRequest(1, "initialize", null));
        handler.handleRequest(buildRequest(null, "notifications/initialized", null));

        JsonRpcResponse response = handler.handleRequest(buildRequest(2, "tools/list", null));

        assertNull(response.getError());
    }

    @Test
    public void handleBatchWithSessionId_appliesOneSessionState() {
        McpProtocolHandler handler = new McpProtocolHandler(registry);
        List<JsonRpcRequest> batch = new ArrayList<JsonRpcRequest>();
        batch.add(buildRequest(1, "initialize", null));
        batch.add(buildRequest(null, "notifications/initialized", null));
        batch.add(buildRequest(2, "tools/list", null));

        List<JsonRpcResponse> responses = handler.handleBatch(SESSION_A, batch);

        assertEquals(2, responses.size());
        assertEquals(1, responses.get(0).getId());
        assertEquals(2, responses.get(1).getId());
        assertNull(responses.get(0).getError());
        assertNull(responses.get(1).getError());

        JsonRpcResponse other = handler.handleRequest(SESSION_B, buildRequest(3, "tools/list", null));
        assertNotNull(other.getError());
    }

    @Test
    public void pingAllowedBeforeInitializeForUnknownSession() {
        McpProtocolHandler handler = new McpProtocolHandler(registry);

        JsonRpcResponse response = handler.handleRequest("unknown-session", buildRequest(1, "ping", null));

        assertNull(response.getError());
        assertNotNull(response.getResult());
    }

    @Test
    public void reInitializeExistingSessionReturnsToInitialized() {
        McpProtocolHandler handler = new McpProtocolHandler(registry);
        initializeSession(handler, SESSION_A);

        JsonRpcResponse reinit = handler.handleRequest(SESSION_A, buildRequest(1, "initialize", null));
        assertNull(reinit.getError());
        Map<?, ?> result = (Map<?, ?>) reinit.getResult();
        assertTrue(result.containsKey("capabilities"));

        // After re-initialize without a second initialized notification, operational methods are gated.
        JsonRpcResponse gated = handler.handleRequest(SESSION_A, buildRequest(2, "tools/list", null));
        assertNotNull(gated.getError());
        assertEquals(JsonRpcError.INVALID_REQUEST, gated.getError().getCode());
    }

    private JsonRpcRequest buildRequest(Object id, String method, Map<String, Object> params) {
        JsonRpcRequest request = new JsonRpcRequest();
        request.setId(id);
        request.setMethod(method);
        request.setParams(params);
        return request;
    }

    private void initializeSession(McpProtocolHandler handler, String sessionId) {
        handler.handleRequest(sessionId, buildRequest(1, "initialize", null));
        handler.handleRequest(sessionId, buildRequest(null, "notifications/initialized", null));
    }
}
