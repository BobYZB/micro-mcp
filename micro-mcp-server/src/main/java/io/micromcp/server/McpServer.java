package io.micromcp.server;

import io.micromcp.core.DefaultMcpRegistry;
import io.micromcp.core.Lifecycle;
import io.micromcp.core.McpException;
import io.micromcp.core.McpRegistry;
import io.micromcp.core.ProtocolEra;
import io.micromcp.adapter.ProtocolAdapter;
import io.micromcp.security.SecurityFilterChain;
import io.micromcp.protocol.JsonRpcBatchEntry;
import io.micromcp.protocol.JsonRpcCodec;
import io.micromcp.protocol.JsonRpcError;
import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.protocol.JsonRpcResponse;
import io.micromcp.protocol.ProtocolHandler;
import io.micromcp.transport.McpTransport;
import io.micromcp.transport.MessageContext;
import io.micromcp.transport.MessageHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Assembles and manages the micro-mcp server lifecycle.
 *
 * <p>On {@link #start()}: wires the message handler pipeline
 * (transport → codec → protocol handler) and starts the transport.
 * On {@link #stop()}: stops the transport.
 */
public class McpServer implements Lifecycle {

    private static final Logger log = LoggerFactory.getLogger(McpServer.class);

    private final McpTransport transport;
    private final McpRegistry registry;
    private final ProtocolHandler protocolHandler;
    private final JsonRpcCodec codec;
    private final List<ProtocolAdapter> adapters;
    private final SecurityFilterChain securityFilterChain;
    private final ProtocolEraDetector eraDetector;

    McpServer(McpTransport transport, McpRegistry registry,
              ProtocolHandler protocolHandler, JsonRpcCodec codec,
              List<ProtocolAdapter> adapters, SecurityFilterChain securityFilterChain,
              ProtocolEraDetector eraDetector) {
        this.transport = transport;
        this.registry = registry;
        this.protocolHandler = protocolHandler;
        this.codec = codec;
        this.adapters = Collections.unmodifiableList(new ArrayList<ProtocolAdapter>(adapters));
        this.securityFilterChain = securityFilterChain;
        this.eraDetector = eraDetector;
    }

    /**
     * Returns a new {@link McpServerBuilder}.
     */
    public static McpServerBuilder builder() {
        return new McpServerBuilder();
    }

    /**
     * Returns the central MCP registry (tools, resources, prompts).
     */
    public McpRegistry getRegistry() {
        return registry;
    }

    /**
     * Returns protocol adapters managed by this server.
     */
    public List<ProtocolAdapter> getAdapters() {
        return adapters;
    }

    @Override
    public void start() throws McpException {
        if (isRunning()) {
            return;
        }

        for (ProtocolAdapter adapter : adapters) {
            adapter.start();
        }

        // Wire: transport → codec → protocol handler (with optional security chain)
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return handleMessage(context);
            }

            @Override
            public void onSessionClosed(String sessionId) {
                protocolHandler.endSession(sessionId);
            }
        });

        transport.start();
        log.info("McpServer started (transport={})", transport.getType());
    }

    @Override
    public void stop() {
        if (!isRunning()) {
            return;
        }
        transport.stop();
        for (ProtocolAdapter adapter : adapters) {
            adapter.stop();
        }
        log.info("McpServer stopped");
    }

    @Override
    public boolean isRunning() {
        return transport.isRunning();
    }

    // -------------------------------------------------------------------------
    // Internal: decode → handle → encode
    // -------------------------------------------------------------------------

    private String handleMessage(MessageContext context) {
        List<JsonRpcBatchEntry> entries;
        try {
            entries = codec.decodeBatch(context.getRawMessage());
        } catch (JsonRpcException e) {
            // Parse / invalid request error — id is unknown, use null
            JsonRpcResponse errorResponse = new JsonRpcResponse();
            errorResponse.setId(null);
            errorResponse.setError(e.getError());
            return codec.encodeResponse(errorResponse);
        }

        List<JsonRpcResponse> responses = new ArrayList<JsonRpcResponse>();
        for (JsonRpcBatchEntry entry : entries) {
            if (!entry.isValid()) {
                JsonRpcResponse errorResponse = new JsonRpcResponse();
                errorResponse.setId(entry.getId());
                errorResponse.setError(entry.getError());
                responses.add(errorResponse);
                continue;
            }

            JsonRpcRequest request = entry.getRequest();
            JsonRpcResponse response;
            if (securityFilterChain != null) {
                response = securityFilterChain.process(context, request);
            } else {
                String sessionId = sessionId(context);
                ProtocolEra era = eraDetector.detect(context, request);
                response = protocolHandler.handleRequest(sessionId, era, request);
            }
            if (response != null) {
                responses.add(response);
            }
        }

        if (responses.isEmpty()) {
            return null;
        }
        if (entries.size() == 1) {
            return codec.encodeResponse(responses.get(0));
        }
        return codec.encodeResponses(responses);
    }

    private String sessionId(MessageContext context) {
        String sessionId = context.getSessionId();
        return sessionId != null ? sessionId : "default";
    }
}
