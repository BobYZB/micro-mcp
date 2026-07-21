package io.micromcp.adapter.rest;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Minimal in-process HTTP server for testing RestToolInvoker.
 * Responds with a fixed status code and body to all requests.
 * Captures the last request path and headers for assertion.
 */
@SuppressWarnings("restriction")
public class MockHttpServer {

    private final int statusCode;
    private final String responseBody;
    private final int port;
    private final Map<String, String> responseHeaders = new LinkedHashMap<String, String>();
    private HttpServer server;

    private volatile String lastRequestPath = "";
    private volatile String lastRequestMethod = "";
    private volatile String lastRequestBody = "";
    private volatile Map<String, List<String>> lastRequestHeaders;
    private volatile long responseDelayMillis = 0L;

    public MockHttpServer(int statusCode, String responseBody) throws IOException {
        this.statusCode = statusCode;
        this.responseBody = responseBody;
        this.port = findFreePort();
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.setExecutor(Executors.newSingleThreadExecutor());
        server.createContext("/", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                lastRequestPath = exchange.getRequestURI().toString();
                lastRequestMethod = exchange.getRequestMethod();
                lastRequestHeaders = exchange.getRequestHeaders();
                lastRequestBody = readBody(exchange.getRequestBody());
                delayIfConfigured();
                byte[] bytes = responseBody.getBytes("UTF-8");
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                for (Map.Entry<String, String> header : responseHeaders.entrySet()) {
                    exchange.getResponseHeaders().set(header.getKey(), header.getValue());
                }
                exchange.sendResponseHeaders(statusCode, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            }
        });
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    public void addResponseHeader(String name, String value) {
        responseHeaders.put(name, value);
    }

    public void setResponseDelayMillis(long responseDelayMillis) {
        this.responseDelayMillis = responseDelayMillis;
    }

    public int getPort() {
        return port;
    }

    public String getLastRequestPath() {
        return lastRequestPath;
    }

    public String getLastRequestMethod() {
        return lastRequestMethod;
    }

    public String getLastRequestBody() {
        return lastRequestBody;
    }

    public String getLastRequestHeader(String name) {
        if (lastRequestHeaders == null) return null;
        List<String> values = lastRequestHeaders.get(name);
        return (values != null && !values.isEmpty()) ? values.get(0) : null;
    }

    private static int findFreePort() throws IOException {
        try (ServerSocket s = new ServerSocket(0)) {
            return s.getLocalPort();
        }
    }

    private static String readBody(InputStream inputStream) throws IOException {
        byte[] buffer = new byte[1024];
        StringBuilder body = new StringBuilder();
        int read;
        while ((read = inputStream.read(buffer)) != -1) {
            body.append(new String(buffer, 0, read, "UTF-8"));
        }
        return body.toString();
    }

    private void delayIfConfigured() {
        if (responseDelayMillis <= 0) {
            return;
        }
        try {
            Thread.sleep(responseDelayMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
