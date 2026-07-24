package io.micromcp.example;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import io.micromcp.server.McpServer;
import io.micromcp.server.StandaloneMcpServer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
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
        HttpServer restServer = startRestServer(restPort);
        McpServer mcpServer = startMcpServer(restPort, mcpPort);
        return new SimpleRestExample(restServer, mcpServer);
    }

    private static HttpServer startRestServer(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/api/users", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                String method = exchange.getRequestMethod();
                String path = exchange.getRequestURI().getPath();
                String response;
                int status;
                if ("GET".equalsIgnoreCase(method) && "/api/users".equals(path)) {
                    response = "[{\"id\":\"1\",\"name\":\"Alice\"},{\"id\":\"2\",\"name\":\"Bob\"}]";
                    status = 200;
                } else if ("GET".equalsIgnoreCase(method) && path.matches("/api/users/[^/]+")) {
                    String id = path.substring(path.lastIndexOf('/') + 1);
                    response = "{\"id\":\"" + id + "\",\"name\":\"Alice\"}";
                    status = 200;
                } else if ("POST".equalsIgnoreCase(method) && "/api/users".equals(path)) {
                    String body = readAll(exchange.getRequestBody());
                    String name = extractName(body);
                    response = "{\"id\":\"123\",\"name\":\"" + name + "\"}";
                    status = 201;
                } else {
                    response = "{\"error\":\"not found\"}";
                    status = 404;
                }
                writeJsonResponse(exchange, status, response);
            }
        });
        server.setExecutor(null);
        server.start();
        return server;
    }

    private static McpServer startMcpServer(int restPort, int mcpPort) throws IOException {
        Properties properties = new Properties();
        properties.setProperty("server.name", "micro-mcp-example");
        properties.setProperty("server.version", "1.0.0");
        properties.setProperty("transport.type", "sse");
        properties.setProperty("transport.host", "127.0.0.1");
        properties.setProperty("transport.port", String.valueOf(mcpPort));
        properties.setProperty("transport.basePath", "/mcp");
        properties.setProperty("rest.baseUrl", "http://127.0.0.1:" + restPort);
        properties.setProperty("rest.scanPackages", "io.micromcp.example.controller");
        properties.setProperty("rest.connectTimeout", "2000");
        properties.setProperty("rest.readTimeout", "5000");

        McpServer server = StandaloneMcpServer.buildFromProperties(properties);
        server.start();
        return server;
    }

    private static void writeJsonResponse(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        OutputStream os = exchange.getResponseBody();
        try {
            os.write(bytes);
        } finally {
            os.close();
        }
    }

    private static String readAll(InputStream input) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();
        return sb.toString();
    }

    private static String extractName(String json) {
        int index = json.indexOf("\"name\"");
        if (index < 0) {
            return "Unknown";
        }
        int colon = json.indexOf(':', index + 6);
        if (colon < 0) {
            return "Unknown";
        }
        int quoteStart = json.indexOf('"', colon + 1);
        if (quoteStart < 0) {
            return "Unknown";
        }
        int quoteEnd = json.indexOf('"', quoteStart + 1);
        if (quoteEnd < 0) {
            return "Unknown";
        }
        return json.substring(quoteStart + 1, quoteEnd);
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
