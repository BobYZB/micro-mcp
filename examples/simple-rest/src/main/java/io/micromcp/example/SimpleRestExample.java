package io.micromcp.example;

import com.sun.net.httpserver.HttpServer;
import io.micromcp.server.McpServer;

import java.util.concurrent.CountDownLatch;

/**
 * Bootstraps the sample REST service and the micro-mcp MCP server.
 */
@SuppressWarnings("restriction")
public final class SimpleRestExample {

    private final HttpServer restServer;
    private final McpServer mcpServer;

    private SimpleRestExample(HttpServer restServer, McpServer mcpServer) {
        this.restServer = restServer;
        this.mcpServer = mcpServer;
    }

    public static SimpleRestExample start(int restPort, int mcpPort) throws Exception {
        throw new UnsupportedOperationException("not implemented");
    }

    public boolean isRunning() {
        return mcpServer != null && mcpServer.isRunning();
    }

    public void stop() {
        if (mcpServer != null) {
            mcpServer.stop();
        }
        if (restServer != null) {
            restServer.stop(0);
        }
    }

    public static void main(String[] args) throws Exception {
        SimpleRestExample runner = start(8081, 8080);
        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            @Override
            public void run() {
                runner.stop();
            }
        }, "micro-mcp-example-shutdown"));
        new CountDownLatch(1).await();
    }
}
