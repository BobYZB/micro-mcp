package io.micromcp.protocol;

import io.micromcp.core.McpRegistry;
import io.micromcp.core.ProtocolEra;
import io.micromcp.core.ProtocolVersion;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Modern (stateless) MCP protocol handler for the 2026-07-28 protocol model.
 *
 * <p>No initialize handshake is required. The handler supports
 * {@code server/discover} and the same operational methods as the legacy handler.
 * {@code initialize} and {@code notifications/initialized} return
 * {@code METHOD_NOT_FOUND}.
 */
public class ModernProtocolHandler extends AbstractProtocolHandler {

    private final String advertisedProtocolVersion;

    public ModernProtocolHandler(McpRegistry registry, String serverName,
                                 String serverVersion, String advertisedProtocolVersion) {
        super(registry, serverName, serverVersion);
        ProtocolVersion parsed = ProtocolVersion.parse(advertisedProtocolVersion);
        if (parsed == null || !parsed.isSupported() || parsed.getEra() != ProtocolEra.MODERN) {
            throw new IllegalArgumentException(
                    "Unsupported advertised protocol version: " + advertisedProtocolVersion);
        }
        this.advertisedProtocolVersion = advertisedProtocolVersion;
        handlers.put("server/discover", new DiscoverHandler());
    }

    @Override
    protected boolean isAllowedBeforeReady(String sessionId, String method) {
        return true;
    }

    // -------------------------------------------------------------------------
    // server/discover
    // -------------------------------------------------------------------------

    private final class DiscoverHandler implements MethodHandler {
        @Override
        public Object handle(Map<String, Object> params) throws JsonRpcException {
            Map<String, Object> result = new LinkedHashMap<String, Object>();
            result.put("protocolVersion", advertisedProtocolVersion);

            Map<String, Object> capabilities = new LinkedHashMap<String, Object>();
            capabilities.put("tools", Collections.singletonMap("listChanged", true));
            Map<String, Object> resourcesCapability = new LinkedHashMap<String, Object>();
            resourcesCapability.put("listChanged", true);
            resourcesCapability.put("subscribe", true);
            capabilities.put("resources", resourcesCapability);
            capabilities.put("prompts", Collections.singletonMap("listChanged", true));
            result.put("capabilities", capabilities);

            Map<String, Object> serverInfo = new LinkedHashMap<String, Object>();
            serverInfo.put("name", serverName);
            serverInfo.put("version", serverVersion);
            result.put("serverInfo", serverInfo);

            return result;
        }
    }
}
