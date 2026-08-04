package io.micromcp.sdk;

import io.micromcp.core.annotation.McpParam;
import io.micromcp.core.annotation.McpTool;
import io.micromcp.core.annotation.McpToolSource;
import io.micromcp.server.McpServer;
import io.micromcp.transport.McpTransport;
import io.micromcp.transport.MessageContext;
import io.micromcp.transport.MessageHandler;
import io.micromcp.transport.TransportConfig;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class MicroMcpTest {

    @McpToolSource
    public static class UserTools {
        @McpTool(name = "sdk_users_get", description = "Get user")
        public String getUser(@McpParam(name = "id") String id) {
            return id;
        }
    }

    @Test
    public void testBuildScansPackages() {
        McpServer server = MicroMcp.builder()
                .transport(new StubTransport())
                .restBaseUrl("http://localhost:8080")
                .scanPackage("io.micromcp.sdk")
                .build();

        assertNotNull(server.getRegistry().getTool("sdk_users_get"));
    }

    @Test
    public void testBuildRegistersOpenApiSpec() {
        String spec = "{\"openapi\":\"3.0.3\",\"paths\":{\"/health\":{\"get\":{\"operationId\":\"sdkHealth\"}}}}";

        McpServer server = MicroMcp.builder()
                .transport(new StubTransport())
                .restBaseUrl("http://localhost:8080")
                .openApiSpec(spec)
                .build();

        assertNotNull(server.getRegistry().getTool("sdkHealth"));
    }

    @Test
    public void testStartStartsTransport() throws Exception {
        StubTransport transport = new StubTransport();

        McpServer server = MicroMcp.builder()
                .transport(transport)
                .start();

        assertTrue(server.isRunning());
        assertTrue(transport.running);
        server.stop();
    }

    @Test
    public void testBuildWithStreamableHttpTransport() {
        McpServer server = MicroMcp.builder()
                .streamableHttpTransport("127.0.0.1", 0)
                .build();

        assertNotNull(server);
    }

    @Test
    public void testBuildWithStdioTransport() {
        McpServer server = MicroMcp.builder()
                .stdioTransport(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream())
                .build();

        assertNotNull(server);
    }

    @Test
    public void testBuildWithTransportByType() {
        TransportConfig config = new TransportConfig();
        config.setHost("127.0.0.1");
        config.setPort(0);

        McpServer server = MicroMcp.builder()
                .transport("sse", config)
                .build();

        assertNotNull(server);
    }

    @Test
    public void testBuildWithStreamableHttpTransportByType() {
        TransportConfig config = new TransportConfig();
        config.setHost("127.0.0.1");
        config.setPort(0);

        McpServer server = MicroMcp.builder()
                .transport("streamable-http", config)
                .build();

        assertNotNull(server);
    }

    @Test
    public void testBuildWithWebSocketTransport() {
        McpServer server = MicroMcp.builder()
                .webSocketTransport("127.0.0.1", 0)
                .build();

        assertNotNull(server);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testBuildWithUnknownTransportTypeThrows() {
        TransportConfig config = new TransportConfig();

        MicroMcp.builder()
                .transport("grpc", config)
                .build();
    }

    @Test
    public void testApiKeySecurityIsWired() throws Exception {
        StubTransport transport = new StubTransport();

        McpServer server = MicroMcp.builder()
                .transport(transport)
                .apiKey("secret", "alice")
                .build();
        server.start();

        try {
            String response = transport.simulateIncomingMessage(new MessageContext(
                    "default", "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}",
                    null, System.currentTimeMillis()));

            assertNotNull(response);
            assertTrue("Expected authentication error, got: " + response,
                    response.contains("-32001"));
        } finally {
            server.stop();
        }
    }

    @Test
    public void testRateLimitSecurityIsWired() throws Exception {
        StubTransport transport = new StubTransport();

        McpServer server = MicroMcp.builder()
                .transport(transport)
                .rateLimit(1, 60000, "BY_SESSION")
                .build();
        server.start();

        try {
            transport.simulateIncomingMessage(new MessageContext(
                    "default", "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}",
                    null, System.currentTimeMillis()));
            String response = transport.simulateIncomingMessage(new MessageContext(
                    "default", "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"ping\"}",
                    null, System.currentTimeMillis()));

            assertNotNull(response);
            assertTrue("Expected rate-limit error, got: " + response,
                    response.contains("-32003"));
        } finally {
            server.stop();
        }
    }

    private static final class StubTransport implements McpTransport {
        private boolean running;
        private MessageHandler messageHandler;

        @Override
        public void setMessageHandler(MessageHandler handler) {
            this.messageHandler = handler;
        }

        String simulateIncomingMessage(MessageContext context) {
            if (messageHandler == null) {
                return null;
            }
            return messageHandler.onMessage(context);
        }

        @Override
        public void sendMessage(String sessionId, String message) {
        }

        @Override
        public void broadcast(String message) {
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
    }
}
