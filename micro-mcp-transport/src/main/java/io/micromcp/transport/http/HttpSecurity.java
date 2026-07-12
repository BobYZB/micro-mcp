package io.micromcp.transport.http;

import com.sun.net.httpserver.HttpExchange;
import io.micromcp.transport.SecurityConfig;
import io.micromcp.transport.TransportConfig;

import java.io.IOException;

@SuppressWarnings("restriction")
public final class HttpSecurity {

    private HttpSecurity() {
    }

    public static boolean authorize(HttpExchange exchange, TransportConfig config) throws IOException {
        SecurityConfig security = config.getSecurity();
        applyCors(exchange, security);
        if (security == null || !security.isEnabled()) {
            return true;
        }

        if (!isOriginAllowed(exchange, security)) {
            exchange.sendResponseHeaders(403, -1);
            return false;
        }

        String bearerToken = security.getBearerToken();
        if (bearerToken != null && !bearerToken.isEmpty()) {
            String authorization = exchange.getRequestHeaders().getFirst("Authorization");
            if (!("Bearer " + bearerToken).equals(authorization)) {
                exchange.getResponseHeaders().set("WWW-Authenticate", "Bearer");
                exchange.sendResponseHeaders(401, -1);
                return false;
            }
        }

        return true;
    }

    public static boolean handleOptions(HttpExchange exchange, TransportConfig config) throws IOException {
        if (!"OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            return false;
        }
        if (authorize(exchange, config)) {
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers",
                    "Authorization, Content-Type, Mcp-Session-Id, MCP-Protocol-Version");
            exchange.sendResponseHeaders(204, -1);
        }
        return true;
    }

    private static void applyCors(HttpExchange exchange, SecurityConfig security) {
        String origin = exchange.getRequestHeaders().getFirst("Origin");
        if (security != null && security.isEnabled()
                && origin != null && security.getAllowedOrigins().contains(origin)) {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", origin);
            exchange.getResponseHeaders().set("Vary", "Origin");
            return;
        }
        if (security == null || !security.isEnabled()) {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        }
    }

    private static boolean isOriginAllowed(HttpExchange exchange, SecurityConfig security) {
        String origin = exchange.getRequestHeaders().getFirst("Origin");
        return origin == null
                || security.getAllowedOrigins().isEmpty()
                || security.getAllowedOrigins().contains(origin);
    }
}
