package io.micromcp.server;

import io.micromcp.core.McpException;
import io.micromcp.transport.McpTransport;
import io.micromcp.transport.MessageHandler;
import org.junit.Test;

import static org.junit.Assert.*;

public class McpServerBuilderTest {

    // Stub transport that does nothing
    static class NoopTransport implements McpTransport {
        boolean started = false;
        boolean stopped = false;

        @Override public void start() { started = true; }
        @Override public void stop() { stopped = true; }
        @Override public boolean isRunning() { return started && !stopped; }
        @Override public void setMessageHandler(MessageHandler h) {}
        @Override public void sendMessage(String sessionId, String message) {}
        @Override public void broadcast(String message) {}
        @Override public String getType() { return "noop"; }
    }

    @Test
    public void testBuildWithDefaults() {
        McpServer server = new McpServerBuilder()
                .transport(new NoopTransport())
                .build();
        assertNotNull(server);
    }

    @Test
    public void testStartSetsRunning() throws McpException {
        NoopTransport transport = new NoopTransport();
        McpServer server = new McpServerBuilder()
                .transport(transport)
                .build();

        server.start();
        assertTrue(server.isRunning());
        assertTrue(transport.started);
    }

    @Test
    public void testStopClearsRunning() throws McpException {
        NoopTransport transport = new NoopTransport();
        McpServer server = new McpServerBuilder()
                .transport(transport)
                .build();

        server.start();
        server.stop();
        assertFalse(server.isRunning());
        assertTrue(transport.stopped);
    }

    @Test
    public void testServerNameAndVersion() throws McpException {
        NoopTransport transport = new NoopTransport();
        // just verify build doesn't throw with custom name/version
        McpServer server = new McpServerBuilder()
                .serverName("test-server")
                .serverVersion("2.0.0")
                .transport(transport)
                .build();
        assertNotNull(server);
    }

    @Test
    public void testCustomRegistry() throws McpException {
        NoopTransport transport = new NoopTransport();
        DefaultMcpRegistry registry = new DefaultMcpRegistry();
        McpServer server = new McpServerBuilder()
                .transport(transport)
                .registry(registry)
                .build();
        server.start();
        assertTrue(server.isRunning());
    }
}
