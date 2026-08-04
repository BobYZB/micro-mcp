package io.micromcp.server;

import io.micromcp.adapter.AdapterConfig;
import io.micromcp.adapter.ProtocolAdapter;
import io.micromcp.core.DefaultMcpRegistry;
import io.micromcp.core.McpRegistry;
import io.micromcp.core.PromptDefinition;
import io.micromcp.core.ResourceDefinition;
import io.micromcp.core.ToolDefinition;
import io.micromcp.protocol.McpProtocolHandler;
import io.micromcp.transport.McpTransport;
import io.micromcp.transport.MessageContext;
import io.micromcp.transport.MessageHandler;
import io.micromcp.transport.TransportConfig;
import io.micromcp.transport.sse.SseTransport;
import io.micromcp.transport.stdio.StdioTransport;
import io.micromcp.transport.streamablehttp.StreamableHttpTransport;
import org.junit.After;
import org.junit.Test;

import java.net.ServerSocket;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Tests for McpServerBuilder and McpServer lifecycle + message routing.
 */
public class McpServerTest {

    private McpServer server;

    @After
    public void tearDown() {
        if (server != null && server.isRunning()) {
            server.stop();
        }
    }

    // --- McpServerBuilder ---

    @Test
    public void testBuilderCreatesServer() {
        server = McpServer.builder()
                .transport(stubTransport())
                .build();

        assertNotNull(server);
    }

    @Test
    public void testBuilderProvidesDefaultRegistry() {
        server = McpServer.builder()
                .transport(stubTransport())
                .build();

        assertNotNull(server.getRegistry());
    }

    @Test
    public void testBuilderAcceptsCustomRegistry() {
        McpRegistry customRegistry = new DefaultMcpRegistry();
        server = McpServer.builder()
                .transport(stubTransport())
                .registry(customRegistry)
                .build();

        assertSame(customRegistry, server.getRegistry());
    }

    @Test
    public void testBuilderScansAndRegistersRestTools() {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        server = McpServer.builder()
                .transport(stubTransport())
                .restAdapter(config)
                .scanPackage("io.micromcp.server.fixture")
                .build();

        ToolDefinition tool = server.getRegistry().getTool("users_get");
        assertNotNull(tool);
        assertNotNull(tool.getInvoker());
    }

    @Test
    public void testBuilderScansAndRegistersResourcesAndPrompts() throws Exception {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        server = McpServer.builder()
                .transport(stubTransport())
                .restAdapter(config)
                .scanPackage("io.micromcp.server.fixture")
                .build();

        ResourceDefinition resource = server.getRegistry().getResource("config://server");
        assertNotNull(resource);
        assertEquals("{\"server\":\"test\"}",
                resource.getReader().read("config://server").getText());

        PromptDefinition prompt = server.getRegistry().getPrompt("welcome");
        assertNotNull(prompt);
        Map<String, String> args = new HashMap<String, String>();
        args.put("name", "Bob");
        assertEquals("Welcome, Bob",
                prompt.getRenderer().render(args).getMessages().get(0).getContent().getText());
    }

    @Test(expected = IllegalStateException.class)
    public void testBuilderRejectsDuplicateToolNamesAcrossSources() {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");
        String openApi = "{"
                + "\"openapi\":\"3.0.3\","
                + "\"paths\":{\"/users/{id}\":{\"get\":{"
                + "\"operationId\":\"users_get\","
                + "\"summary\":\"Duplicate user tool\""
                + "}}}"
                + "}";

        McpServer.builder()
                .transport(stubTransport())
                .restAdapter(config)
                .scanPackage("io.micromcp.server.fixture")
                .openApiSpec(openApi)
                .build();
    }

    @Test(expected = IllegalStateException.class)
    public void testBuilderRejectsDuplicateResourceUrisAcrossSources() {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");
        McpRegistry registry = new DefaultMcpRegistry();
        registry.registerResource(ResourceDefinition.builder()
                .uri("config://server")
                .name("Existing")
                .build());

        McpServer.builder()
                .transport(stubTransport())
                .registry(registry)
                .restAdapter(config)
                .scanPackage("io.micromcp.server.fixture")
                .build();
    }

    @Test(expected = IllegalStateException.class)
    public void testBuilderRejectsDuplicatePromptNamesAcrossSources() {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");
        McpRegistry registry = new DefaultMcpRegistry();
        registry.registerPrompt(PromptDefinition.builder()
                .name("welcome")
                .description("Existing")
                .build());

        McpServer.builder()
                .transport(stubTransport())
                .registry(registry)
                .restAdapter(config)
                .scanPackage("io.micromcp.server.fixture")
                .build();
    }

    @Test
    public void testBuilderUsesScanPackagesFromRestConfig() {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");
        config.getScanPackages().add("io.micromcp.server.fixture");

        server = McpServer.builder()
                .transport(stubTransport())
                .restAdapter(config)
                .build();

        assertNotNull(server.getRegistry().getTool("users_get"));
    }

    @Test
    public void testServerStartsAndStopsManagedAdapters() throws Exception {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        server = McpServer.builder()
                .transport(stubTransport())
                .restAdapter(config)
                .scanPackage("io.micromcp.server.fixture")
                .build();

        ProtocolAdapter adapter = server.getAdapters().get(0);
        assertFalse(adapter.isRunning());

        server.start();
        assertTrue(adapter.isRunning());

        server.stop();
        assertFalse(adapter.isRunning());
    }

    @Test
    public void testBuilderFluentApiReturnsBuilder() {
        // All builder methods must return the builder for chaining
        McpServerBuilder builder = McpServer.builder()
                .serverName("test-server")
                .serverVersion("1.0.0")
                .transport(stubTransport());

        assertNotNull(builder);
        server = builder.build();
        assertNotNull(server);
    }

    @Test(expected = IllegalStateException.class)
    public void testBuilderRequiresTransport() {
        // Building without a transport should throw
        McpServer.builder().build();
    }

    // --- McpServer lifecycle ---

    @Test
    public void testServerIsNotRunningBeforeStart() {
        server = McpServer.builder()
                .transport(stubTransport())
                .build();

        assertFalse(server.isRunning());
    }

    @Test
    public void testServerIsRunningAfterStart() throws Exception {
        server = McpServer.builder()
                .transport(stubTransport())
                .build();
        server.start();

        assertTrue(server.isRunning());
    }

    @Test
    public void testServerIsNotRunningAfterStop() throws Exception {
        server = McpServer.builder()
                .transport(stubTransport())
                .build();
        server.start();
        server.stop();

        assertFalse(server.isRunning());
    }

    @Test
    public void testStartTwiceIsIdempotent() throws Exception {
        server = McpServer.builder()
                .transport(stubTransport())
                .build();
        server.start();
        server.start(); // must not throw

        assertTrue(server.isRunning());
    }

    @Test
    public void testStopWithoutStartDoesNotThrow() {
        server = McpServer.builder()
                .transport(stubTransport())
                .build();

        server.stop(); // must not throw
        assertFalse(server.isRunning());
    }

    // --- Message routing: transport → codec → protocol handler ---

    @Test
    public void testServerWiresMessageHandlerToTransport() throws Exception {
        // Use a recording stub transport to verify setMessageHandler was called
        RecordingStubTransport recordingTransport = new RecordingStubTransport();
        server = McpServer.builder()
                .transport(recordingTransport)
                .build();
        server.start();

        assertTrue("Expected setMessageHandler to be called on transport",
                recordingTransport.isMessageHandlerSet());
    }

    @Test
    public void testPingRequestRoutedThroughCodecAndHandler() throws Exception {
        RecordingStubTransport recordingTransport = new RecordingStubTransport();
        server = McpServer.builder()
                .transport(recordingTransport)
                .build();
        server.start();

        // Simulate the transport receiving a ping message
        String pingJson = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}";
        MessageContext ctx = new MessageContext("session-1", pingJson, null,
                System.currentTimeMillis());
        String response = recordingTransport.simulateIncomingMessage(ctx);

        assertNotNull(response);
        assertTrue("Expected JSON-RPC 2.0 response, got: " + response,
                response.contains("\"jsonrpc\""));
        assertTrue("Expected id:1 in response, got: " + response,
                response.contains("\"id\""));
        assertFalse("Expected no error in ping response, got: " + response,
                response.contains("\"error\""));
    }

    @Test
    public void testInitializeRequestReturnsProtocolVersion() throws Exception {
        RecordingStubTransport recordingTransport = new RecordingStubTransport();
        server = McpServer.builder()
                .transport(recordingTransport)
                .build();
        server.start();

        String initJson = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\"}";
        MessageContext ctx = new MessageContext("session-1", initJson, null,
                System.currentTimeMillis());
        String response = recordingTransport.simulateIncomingMessage(ctx);

        assertNotNull(response);
        assertTrue("Expected protocolVersion in response, got: " + response,
                response.contains("protocolVersion"));
    }

    @Test
    public void testUnknownMethodReturnsMethodNotFoundError() throws Exception {
        RecordingStubTransport recordingTransport = new RecordingStubTransport();
        server = McpServer.builder()
                .transport(recordingTransport)
                .build();
        server.start();
        initialize(recordingTransport);

        String json = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"no/such/method\"}";
        MessageContext ctx = new MessageContext("session-1", json, null,
                System.currentTimeMillis());
        String response = recordingTransport.simulateIncomingMessage(ctx);

        assertNotNull(response);
        assertTrue("Expected error response, got: " + response,
                response.contains("\"error\""));
        assertTrue("Expected -32601 (METHOD_NOT_FOUND), got: " + response,
                response.contains("-32601"));
    }

    @Test
    public void testInvalidJsonReturnsParseError() throws Exception {
        RecordingStubTransport recordingTransport = new RecordingStubTransport();
        server = McpServer.builder()
                .transport(recordingTransport)
                .build();
        server.start();

        String badJson = "not valid json at all";
        MessageContext ctx = new MessageContext("session-1", badJson, null,
                System.currentTimeMillis());
        String response = recordingTransport.simulateIncomingMessage(ctx);

        assertNotNull(response);
        assertTrue("Expected error response, got: " + response,
                response.contains("\"error\""));
        assertTrue("Expected -32700 (PARSE_ERROR), got: " + response,
                response.contains("-32700"));
    }

    @Test
    public void testBatchRequestRoutedThroughCodecAndHandler() throws Exception {
        RecordingStubTransport recordingTransport = new RecordingStubTransport();
        server = McpServer.builder()
                .transport(recordingTransport)
                .build();
        server.start();

        String json = "[{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"},"
                + "{\"jsonrpc\":\"2.0\",\"method\":\"ping\"},"
                + "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"ping\"}]";
        String response = recordingTransport.simulateIncomingMessage(new MessageContext(
                "session-1", json, null, System.currentTimeMillis()));

        assertNotNull(response);
        assertTrue(response.startsWith("["));
        assertTrue(response.contains("\"id\":1"));
        assertTrue(response.contains("\"id\":2"));
    }

    @Test
    public void testMixedBatchReturnsPerElementErrors() throws Exception {
        RecordingStubTransport recordingTransport = new RecordingStubTransport();
        server = McpServer.builder()
                .transport(recordingTransport)
                .build();
        server.start();

        String json = "[{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"},"
                + "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":123},"
                + "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"ping\"}]";
        String response = recordingTransport.simulateIncomingMessage(new MessageContext(
                "session-1", json, null, System.currentTimeMillis()));

        assertNotNull(response);
        assertTrue(response.startsWith("["));
        assertTrue("Expected success for id:1, got: " + response, response.contains("\"id\":1"));
        assertTrue("Expected error for id:2, got: " + response, response.contains("\"id\":2") && response.contains("-32600"));
        assertTrue("Expected success for id:3, got: " + response, response.contains("\"id\":3"));
    }

    @Test
    public void testNotificationOnlyMessageReturnsNoResponse() throws Exception {
        RecordingStubTransport recordingTransport = new RecordingStubTransport();
        server = McpServer.builder()
                .transport(recordingTransport)
                .build();
        server.start();

        String response = recordingTransport.simulateIncomingMessage(new MessageContext(
                "session-1",
                "{\"jsonrpc\":\"2.0\",\"method\":\"ping\"}",
                null,
                System.currentTimeMillis()));

        assertNull(response);
    }

    @Test
    public void testTwoSessionsHaveIsolatedLifecycle() throws Exception {
        RecordingStubTransport recordingTransport = new RecordingStubTransport();
        server = McpServer.builder()
                .transport(recordingTransport)
                .build();
        server.start();
        initializeSession(recordingTransport, "session-a");

        String json = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}";
        String ready = recordingTransport.simulateIncomingMessage(new MessageContext(
                "session-a", json, null, System.currentTimeMillis()));
        String notReady = recordingTransport.simulateIncomingMessage(new MessageContext(
                "session-b", json, null, System.currentTimeMillis()));

        assertNotNull(ready);
        assertTrue("Expected success for initialized session, got: " + ready,
                ready.contains("\"result\""));
        assertNotNull(notReady);
        assertTrue("Expected error for uninitialized session, got: " + notReady,
                notReady.contains("\"error\""));
        assertTrue("Expected -32600, got: " + notReady, notReady.contains("-32600"));
    }

    @Test
    public void testSessionClosedDropsProtocolState() throws Exception {
        RecordingStubTransport recordingTransport = new RecordingStubTransport();
        server = McpServer.builder()
                .transport(recordingTransport)
                .build();
        server.start();
        initializeSession(recordingTransport, "session-a");

        String json = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}";
        String before = recordingTransport.simulateIncomingMessage(new MessageContext(
                "session-a", json, null, System.currentTimeMillis()));
        assertTrue("Expected success before close, got: " + before,
                before.contains("\"result\""));

        recordingTransport.simulateSessionClosed("session-a");

        String after = recordingTransport.simulateIncomingMessage(new MessageContext(
                "session-a", json, null, System.currentTimeMillis()));
        assertTrue("Expected error after close, got: " + after,
                after.contains("\"error\""));
        assertTrue("Expected -32600, got: " + after, after.contains("-32600"));
    }

    // --- Real SSE transport integration ---

    @Test
    public void testServerWithRealSseTransportStartsAndStops() throws Exception {
        int port = findFreePort();
        TransportConfig config = new TransportConfig();
        config.setPort(port);
        config.setHost("127.0.0.1");

        server = McpServer.builder()
                .transport(new SseTransport(config))
                .build();
        server.start();

        assertTrue(server.isRunning());

        server.stop();
        assertFalse(server.isRunning());
    }

    @Test
    public void testBuilderSelectsSseTransportByType() throws Exception {
        int port = findFreePort();
        TransportConfig config = new TransportConfig();
        config.setPort(port);
        config.setHost("127.0.0.1");

        server = McpServer.builder()
                .transport("sse", config)
                .build();
        server.start();

        assertTrue(server.isRunning());
        server.stop();
    }

    @Test
    public void testBuilderSelectsStreamableHttpTransportByType() throws Exception {
        int port = findFreePort();
        TransportConfig config = new TransportConfig();
        config.setPort(port);
        config.setHost("127.0.0.1");

        server = McpServer.builder()
                .transport("streamable-http", config)
                .build();
        server.start();

        assertTrue(server.isRunning());
        server.stop();
    }

    @Test
    public void testBuilderSelectsStdioTransportByType() throws Exception {
        TransportConfig config = new TransportConfig();

        server = McpServer.builder()
                .transport("stdio", config)
                .build();

        assertNotNull(server);
    }

    @Test
    public void testBuilderTransportByTypeIsCaseInsensitive() throws Exception {
        int port = findFreePort();
        TransportConfig config = new TransportConfig();
        config.setPort(port);
        config.setHost("127.0.0.1");

        server = McpServer.builder()
                .transport("SSE", config)
                .build();
        server.start();

        assertTrue(server.isRunning());
        server.stop();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testBuilderRejectsUnknownTransportType() {
        TransportConfig config = new TransportConfig();
        config.setType("grpc");

        McpServer.builder()
                .transport("grpc", config)
                .build();
    }

    // --- Helpers ---

    private McpTransport stubTransport() {
        return new RecordingStubTransport();
    }

    private static int findFreePort() throws Exception {
        try (ServerSocket s = new ServerSocket(0)) {
            return s.getLocalPort();
        }
    }

    private void initialize(RecordingStubTransport transport) {
        initializeSession(transport, "session-1");
    }

    private void initializeSession(RecordingStubTransport transport, String sessionId) {
        transport.simulateIncomingMessage(new MessageContext(sessionId,
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\"}",
                null, System.currentTimeMillis()));
        transport.simulateIncomingMessage(new MessageContext(sessionId,
                "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}",
                null, System.currentTimeMillis()));
    }

    /**
     * In-memory stub transport that records whether setMessageHandler was called
     * and allows tests to simulate inbound messages.
     */
    private static final class RecordingStubTransport implements McpTransport {

        private MessageHandler messageHandler;
        private boolean running = false;

        @Override
        public void setMessageHandler(MessageHandler handler) {
            this.messageHandler = handler;
        }

        @Override
        public void sendMessage(String sessionId, String message) {
            // no-op
        }

        @Override
        public void broadcast(String message) {
            // no-op
        }

        @Override
        public String getType() {
            return "stub";
        }

        @Override
        public void start() {
            running = true;
        }

        @Override
        public void stop() {
            running = false;
        }

        @Override
        public boolean isRunning() {
            return running;
        }

        public boolean isMessageHandlerSet() {
            return messageHandler != null;
        }

        public String simulateIncomingMessage(MessageContext ctx) {
            if (messageHandler == null) return null;
            return messageHandler.onMessage(ctx);
        }

        public void simulateSessionClosed(String sessionId) {
            if (messageHandler != null) {
                messageHandler.onSessionClosed(sessionId);
            }
        }
    }
}
