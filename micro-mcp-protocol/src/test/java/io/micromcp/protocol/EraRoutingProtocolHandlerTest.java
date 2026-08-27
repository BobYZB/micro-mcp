package io.micromcp.protocol;

import io.micromcp.core.ProtocolEra;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for {@link EraRoutingProtocolHandler}.
 */
public class EraRoutingProtocolHandlerTest {

    @Test
    public void modernEraRoutesToModernHandler() {
        RecordingHandler legacy = new RecordingHandler("legacy");
        RecordingHandler modern = new RecordingHandler("modern");
        EraRoutingProtocolHandler router = new EraRoutingProtocolHandler(legacy, modern);

        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("server/discover");
        JsonRpcResponse response = router.handleRequest("session-1", ProtocolEra.MODERN, request);

        assertEquals("modern", modern.lastSessionId);
        assertNull(legacy.lastSessionId);
        assertEquals("server/discover", modern.lastMethod);
    }

    @Test
    public void legacyEraRoutesToLegacyHandler() {
        RecordingHandler legacy = new RecordingHandler("legacy");
        RecordingHandler modern = new RecordingHandler("modern");
        EraRoutingProtocolHandler router = new EraRoutingProtocolHandler(legacy, modern);

        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("initialize");
        JsonRpcResponse response = router.handleRequest("session-1", ProtocolEra.LEGACY, request);

        assertEquals("legacy", legacy.lastSessionId);
        assertNull(modern.lastSessionId);
        assertEquals("initialize", legacy.lastMethod);
    }

    @Test
    public void modernBatchRoutesToModernHandler() {
        RecordingHandler legacy = new RecordingHandler("legacy");
        RecordingHandler modern = new RecordingHandler("modern");
        EraRoutingProtocolHandler router = new EraRoutingProtocolHandler(legacy, modern);

        List<JsonRpcRequest> batch = new ArrayList<JsonRpcRequest>();
        batch.add(request("server/discover"));
        batch.add(request("ping"));

        List<JsonRpcResponse> responses = router.handleBatch("session-1", ProtocolEra.MODERN, batch);

        assertEquals(2, modern.batchCount);
        assertEquals(0, legacy.batchCount);
        assertEquals(2, responses.size());
    }

    @Test
    public void legacyBatchRoutesToLegacyHandler() {
        RecordingHandler legacy = new RecordingHandler("legacy");
        RecordingHandler modern = new RecordingHandler("modern");
        EraRoutingProtocolHandler router = new EraRoutingProtocolHandler(legacy, modern);

        List<JsonRpcRequest> batch = new ArrayList<JsonRpcRequest>();
        batch.add(request("initialize"));
        batch.add(request("tools/list"));

        List<JsonRpcResponse> responses = router.handleBatch("session-1", ProtocolEra.LEGACY, batch);

        assertEquals(2, legacy.batchCount);
        assertEquals(0, modern.batchCount);
    }

    @Test
    public void nonEraOverloadDefaultsToLegacy() {
        RecordingHandler legacy = new RecordingHandler("legacy");
        RecordingHandler modern = new RecordingHandler("modern");
        EraRoutingProtocolHandler router = new EraRoutingProtocolHandler(legacy, modern);

        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod("server/discover");
        router.handleRequest("session-1", request);

        assertEquals("legacy", legacy.lastSessionId);
        assertNull(modern.lastSessionId);
    }

    @Test
    public void endSessionClosesBothHandlers() {
        RecordingHandler legacy = new RecordingHandler("legacy");
        RecordingHandler modern = new RecordingHandler("modern");
        EraRoutingProtocolHandler router = new EraRoutingProtocolHandler(legacy, modern);

        router.endSession("session-1");

        assertTrue(legacy.sessionEnded);
        assertTrue(modern.sessionEnded);
    }

    @Test
    public void drainPendingNotificationsOnlyDrainsLegacy() {
        RecordingHandler legacy = new RecordingHandler("legacy");
        RecordingHandler modern = new RecordingHandler("modern");
        EraRoutingProtocolHandler router = new EraRoutingProtocolHandler(legacy, modern);

        List<JsonRpcRequest> drained = router.drainPendingNotifications();

        assertTrue(legacy.drained);
        assertTrue(drained.isEmpty());
        assertTrue(!modern.drained);
    }

    private JsonRpcRequest request(String method) {
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod(method);
        return request;
    }

    private static final class RecordingHandler implements ProtocolHandler {

        private final String name;
        private String lastSessionId;
        private String lastMethod;
        private int batchCount;
        private boolean sessionEnded;
        private boolean drained;

        RecordingHandler(String name) {
            this.name = name;
        }

        @Override
        public JsonRpcResponse handleRequest(String sessionId, JsonRpcRequest request) {
            this.lastSessionId = name;
            this.lastMethod = request != null ? request.getMethod() : null;
            JsonRpcResponse response = new JsonRpcResponse();
            response.setId(request != null ? request.getId() : null);
            return response;
        }

        @Override
        public List<JsonRpcResponse> handleBatch(String sessionId, List<JsonRpcRequest> requests) {
            this.batchCount = requests.size();
            List<JsonRpcResponse> responses = new ArrayList<JsonRpcResponse>();
            for (JsonRpcRequest request : requests) {
                responses.add(handleRequest(sessionId, request));
            }
            return responses;
        }

        @Override
        public void endSession(String sessionId) {
            this.sessionEnded = true;
        }

        @Override
        public List<JsonRpcRequest> drainPendingNotifications() {
            this.drained = true;
            return Collections.emptyList();
        }
    }
}
