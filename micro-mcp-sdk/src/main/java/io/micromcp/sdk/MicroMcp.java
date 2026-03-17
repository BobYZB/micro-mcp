package io.micromcp.sdk;

import io.micromcp.core.McpException;
import io.micromcp.server.McpServer;

public class MicroMcp {
    private final McpServer server;

    MicroMcp(McpServer server) { this.server = server; }

    public static void start() {
        builder().build().startBlocking();
    }

    public static MicroMcpBuilder builder() { return new MicroMcpBuilder(); }

    public void startAsync() {
        Thread t = new Thread(() -> {
            try { server.start(); } catch (McpException e) { throw new RuntimeException(e); }
        }, "micro-mcp-server");
        t.setDaemon(true);
        t.start();
    }

    public void startBlocking() {
        try { server.start(); } catch (McpException e) { throw new RuntimeException(e); }
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        // Block main thread
        try { Thread.currentThread().join(); } catch (InterruptedException ignored) {}
    }

    public void stop() { server.stop(); }
    public boolean isRunning() { return server.isRunning(); }
    public McpServer getServer() { return server; }
}
