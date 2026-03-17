package io.micromcp.example.rest;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.InetSocketAddress;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 简单 REST 服务，提供 /api/users CRUD
 * 标注 @McpExpose 供 micro-mcp 自动发现
 */
public class UserRestService {

    private static final Map<Integer, String> users = new LinkedHashMap<>();
    private static final AtomicInteger idSeq = new AtomicInteger(1);

    public static void main(String[] args) throws Exception {
        // Seed data
        users.put(idSeq.getAndIncrement(), "Alice");
        users.put(idSeq.getAndIncrement(), "Bob");

        HttpServer server = HttpServer.create(new InetSocketAddress(8081), 0);
        server.createContext("/api/users", UserRestService::handleUsers);
        server.start();
        System.out.println("REST service running on http://localhost:8081");
        System.out.println("  GET    /api/users");
        System.out.println("  GET    /api/users/{id}");
        System.out.println("  POST   /api/users");
        System.out.println("  PUT    /api/users/{id}");
        System.out.println("  DELETE /api/users/{id}");
    }

    static void handleUsers(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        String path = ex.getRequestURI().getPath();
        String[] parts = path.split("/");
        boolean hasId = parts.length > 3;
        Integer id = hasId ? Integer.parseInt(parts[3]) : null;

        String response;
        int status = 200;

        switch (method) {
            case "GET":
                if (hasId) {
                    String name = users.get(id);
                    response = name != null
                            ? "{\"id\":" + id + ",\"name\":\"" + name + "\"}"
                            : "{\"error\":\"not found\"}";
                    status = name != null ? 200 : 404;
                } else {
                    StringBuilder sb = new StringBuilder("[");
                    boolean first = true;
                    for (Map.Entry<Integer, String> e : users.entrySet()) {
                        if (!first) sb.append(",");
                        sb.append("{\"id\":").append(e.getKey()).append(",\"name\":\"").append(e.getValue()).append("\"}");
                        first = false;
                    }
                    sb.append("]");
                    response = sb.toString();
                }
                break;
            case "POST":
                String body = new String(ex.getRequestBody().readAllBytes());
                String name = extractField(body, "name");
                int newId = idSeq.getAndIncrement();
                users.put(newId, name);
                response = "{\"id\":" + newId + ",\"name\":\"" + name + "\"}";
                status = 201;
                break;
            case "PUT":
                String putBody = new String(ex.getRequestBody().readAllBytes());
                String newName = extractField(putBody, "name");
                if (users.containsKey(id)) {
                    users.put(id, newName);
                    response = "{\"id\":" + id + ",\"name\":\"" + newName + "\"}";
                } else {
                    response = "{\"error\":\"not found\"}";
                    status = 404;
                }
                break;
            case "DELETE":
                if (users.remove(id) != null) {
                    response = "{\"deleted\":true}";
                } else {
                    response = "{\"error\":\"not found\"}";
                    status = 404;
                }
                break;
            default:
                response = "{\"error\":\"method not allowed\"}";
                status = 405;
        }

        byte[] bytes = response.getBytes();
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.getResponseBody().close();
    }

    static String extractField(String json, String field) {
        String key = "\"" + field + "\"";
        int idx = json.indexOf(key);
        if (idx < 0) return "";
        int colon = json.indexOf(":", idx);
        int start = json.indexOf("\"", colon) + 1;
        int end = json.indexOf("\"", start);
        return json.substring(start, end);
    }
}
