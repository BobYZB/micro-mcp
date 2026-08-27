package io.micromcp.server;

import io.micromcp.core.ProtocolEra;
import io.micromcp.core.ProtocolVersion;
import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.transport.MessageContext;

import java.util.Map;

/**
 * Detects the protocol era for an incoming message.
 *
 * <p>Resolution order:
 * <ol>
 *   <li>{@code MCP-Protocol-Version} header.</li>
 *   <li>Legacy {@code initialize} request with {@code params.protocolVersion}.</li>
 *   <li>Modern self-describing request with {@code params._meta.protocolVersion}.</li>
 *   <li>Transport-specific fallback: Streamable HTTP defaults to modern;
 *       all other transports default to legacy.</li>
 * </ol>
 */
public final class ProtocolEraDetector {

    private final String defaultProtocolVersion;

    public ProtocolEraDetector(String defaultProtocolVersion) {
        this.defaultProtocolVersion = defaultProtocolVersion;
    }

    public ProtocolEra detect(MessageContext context, JsonRpcRequest request) {
        String header = getHeaderIgnoreCase(context.getHeaders(), ProtocolVersion.HEADER_NAME);
        if (header != null) {
            ProtocolVersion version = ProtocolVersion.parse(header);
            if (version != null && version.isSupported()) {
                return version.getEra();
            }
            ProtocolVersion fallback = ProtocolVersion.parse(defaultProtocolVersion);
            return fallback != null ? fallback.getEra() : ProtocolEra.MODERN;
        }

        if (request != null && "initialize".equals(request.getMethod()) && request.getParams() != null) {
            Object requestedVersion = request.getParams().get("protocolVersion");
            if (requestedVersion != null) {
                ProtocolVersion version = ProtocolVersion.parse(requestedVersion.toString());
                if (version != null) {
                    return version.getEra();
                }
            }
        }

        Object meta = request != null && request.getParams() != null
                ? request.getParams().get("_meta")
                : null;
        if (meta instanceof Map) {
            Object versionValue = ((Map<?, ?>) meta).get("protocolVersion");
            if (versionValue != null) {
                ProtocolVersion version = ProtocolVersion.parse(versionValue.toString());
                if (version != null) {
                    return version.getEra();
                }
            }
        }

        if ("streamable-http".equals(context.getTransportType())) {
            return ProtocolEra.MODERN;
        }
        return ProtocolEra.LEGACY;
    }

    private String getHeaderIgnoreCase(Map<String, String> headers, String name) {
        if (headers == null) {
            return null;
        }
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(name)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
