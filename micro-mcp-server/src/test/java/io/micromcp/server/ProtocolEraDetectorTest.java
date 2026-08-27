package io.micromcp.server;

import io.micromcp.core.ProtocolEra;
import io.micromcp.core.ProtocolVersion;
import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.transport.MessageContext;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/**
 * Tests for {@link ProtocolEraDetector}.
 */
public class ProtocolEraDetectorTest {

    private final ProtocolEraDetector detector = new ProtocolEraDetector(
            ProtocolVersion.DEFAULT_MODERN.getValue());

    @Test
    public void modernHeaderResolvesToModern() {
        MessageContext context = contextWithHeader("MCP-Protocol-Version", "2026-07-28");
        assertEquals(ProtocolEra.MODERN, detector.detect(context, request("ping", null)));
    }

    @Test
    public void legacyHeaderResolvesToLegacy() {
        MessageContext context = contextWithHeader("MCP-Protocol-Version", "2025-11-25");
        assertEquals(ProtocolEra.LEGACY, detector.detect(context, request("initialize", legacyInitParams("2025-11-25"))));
    }

    @Test
    public void headerLookupIsCaseInsensitive() {
        MessageContext context = contextWithHeader("mcp-protocol-version", "2026-07-28");
        assertEquals(ProtocolEra.MODERN, detector.detect(context, request("ping", null)));
    }

    @Test
    public void unsupportedHeaderFallsBackToDefaultEra() {
        MessageContext context = contextWithHeader("MCP-Protocol-Version", "2023-01-01");
        assertEquals(ProtocolEra.MODERN, detector.detect(context, request("ping", null)));
    }

    @Test
    public void unparseableHeaderFallsBackToDefaultEra() {
        MessageContext context = contextWithHeader("MCP-Protocol-Version", "not-a-version");
        assertEquals(ProtocolEra.MODERN, detector.detect(context, request("ping", null)));
    }

    @Test
    public void legacyDefaultFallsBackToLegacyEra() {
        ProtocolEraDetector legacyDefaultDetector = new ProtocolEraDetector("2025-11-25");
        MessageContext context = contextWithHeader("MCP-Protocol-Version", "not-a-version");
        assertEquals(ProtocolEra.LEGACY, legacyDefaultDetector.detect(context, request("ping", null)));
    }

    @Test
    public void metaProtocolVersionResolvesToModern() {
        Map<String, Object> params = new HashMap<String, Object>();
        Map<String, Object> meta = new HashMap<String, Object>();
        meta.put("protocolVersion", "2026-07-28");
        params.put("_meta", meta);

        MessageContext context = new MessageContext("session", "", null, System.currentTimeMillis(), "stdio");
        assertEquals(ProtocolEra.MODERN, detector.detect(context, request("server/discover", params)));
    }

    @Test
    public void legacyInitializeProtocolVersionResolvesToLegacy() {
        MessageContext context = new MessageContext("session", "", null, System.currentTimeMillis(), "streamable-http");
        JsonRpcRequest request = request("initialize", legacyInitParams("2025-11-25"));
        assertEquals(ProtocolEra.LEGACY, detector.detect(context, request));
    }

    @Test
    public void legacyInitializeProtocolVersionTakesPrecedenceOverMeta() {
        Map<String, Object> params = legacyInitParams("2025-11-25");
        Map<String, Object> meta = new HashMap<String, Object>();
        meta.put("protocolVersion", "2026-07-28");
        params.put("_meta", meta);

        MessageContext context = new MessageContext("session", "", null, System.currentTimeMillis(), "streamable-http");
        JsonRpcRequest request = request("initialize", params);
        assertEquals(ProtocolEra.LEGACY, detector.detect(context, request));
    }

    @Test
    public void unsupportedLegacyInitializeProtocolVersionStillResolvesToLegacy() {
        MessageContext context = new MessageContext("session", "", null, System.currentTimeMillis(), "streamable-http");
        JsonRpcRequest request = request("initialize", legacyInitParams("2023-01-01"));
        assertEquals(ProtocolEra.LEGACY, detector.detect(context, request));
    }

    @Test
    public void streamableHttpDefaultsToModern() {
        MessageContext context = new MessageContext("session", "", null, System.currentTimeMillis(), "streamable-http");
        assertEquals(ProtocolEra.MODERN, detector.detect(context, request("server/discover", null)));
    }

    @Test
    public void otherTransportsDefaultToLegacy() {
        MessageContext context = new MessageContext("session", "", null, System.currentTimeMillis(), "stdio");
        assertEquals(ProtocolEra.LEGACY, detector.detect(context, request("tools/list", null)));
    }

    @Test
    public void nullRequestFallsBackToTransport() {
        MessageContext context = new MessageContext("session", "", null, System.currentTimeMillis(), "streamable-http");
        assertEquals(ProtocolEra.MODERN, detector.detect(context, null));
    }

    private MessageContext contextWithHeader(String name, String value) {
        Map<String, String> headers = new HashMap<String, String>();
        headers.put(name, value);
        return new MessageContext("session", "", headers, System.currentTimeMillis(), "streamable-http");
    }

    private JsonRpcRequest request(String method, Map<String, Object> params) {
        JsonRpcRequest request = new JsonRpcRequest();
        request.setMethod(method);
        request.setParams(params);
        return request;
    }

    private Map<String, Object> legacyInitParams(String protocolVersion) {
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("protocolVersion", protocolVersion);
        Map<String, Object> capabilities = new HashMap<String, Object>();
        params.put("capabilities", capabilities);
        Map<String, Object> clientInfo = new HashMap<String, Object>();
        clientInfo.put("name", "test");
        clientInfo.put("version", "1.0.0");
        params.put("clientInfo", clientInfo);
        return params;
    }
}
