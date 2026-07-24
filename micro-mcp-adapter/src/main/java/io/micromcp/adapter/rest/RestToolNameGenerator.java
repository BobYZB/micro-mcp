package io.micromcp.adapter.rest;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Generates MCP tool names from REST HTTP method and path.
 *
 * <p>Follows the FR-005 naming table:
 * <ul>
 *   <li>{@code GET /api/users} -&gt; {@code users_list}</li>
 *   <li>{@code GET /api/users/{id}} -&gt; {@code users_getById}</li>
 *   <li>{@code POST /api/users} -&gt; {@code users_create}</li>
 *   <li>{@code PUT /api/users/{id}} -&gt; {@code users_updateById}</li>
 *   <li>{@code DELETE /api/users/{id}} -&gt; {@code users_deleteById}</li>
 * </ul>
 */
final class RestToolNameGenerator {

    private static final String FALLBACK_NAME = "openapi_tool";

    private RestToolNameGenerator() {
    }

    /**
     * Derives a tool name from an HTTP method and path.
     *
     * @param httpMethod HTTP method in upper case (e.g. "GET")
     * @param path       path template (e.g. "/api/users/{id}")
     * @return snake_case tool name
     */
    static String generate(String httpMethod, String path) {
        if (httpMethod == null) {
            httpMethod = "";
        }
        if (path == null) {
            path = "";
        }

        String method = httpMethod.toUpperCase(Locale.ROOT);
        List<String> segments = splitSegments(path);
        List<String> resourceSegments = new ArrayList<String>();
        String trailingParam = null;

        for (int i = 0; i < segments.size(); i++) {
            String segment = segments.get(i);
            String paramName = extractPathParamName(segment);
            if (paramName != null) {
                if (i == segments.size() - 1) {
                    trailingParam = paramName;
                }
            } else {
                resourceSegments.add(sanitize(segment));
            }
        }

        if (!resourceSegments.isEmpty()
                && "api".equalsIgnoreCase(resourceSegments.get(0))
                && resourceSegments.size() > 1) {
            resourceSegments.remove(0);
        }

        String resource = join(resourceSegments, "_");
        if (resource.isEmpty()) {
            resource = "root";
        }

        String action = deriveAction(method, trailingParam);
        return resource + "_" + action;
    }

    /**
     * Sanitizes a raw string into a snake_case identifier.
     *
     * @param raw raw string
     * @return sanitized string
     */
    static String sanitize(String raw) {
        if (raw == null) {
            raw = "";
        }
        String normalized = raw.replaceAll("[^A-Za-z0-9]+", "_");
        normalized = normalized.replaceAll("_+", "_");
        normalized = normalized.replaceAll("^_|_$", "");
        return normalized.isEmpty() ? FALLBACK_NAME : normalized;
    }

    private static List<String> splitSegments(String path) {
        List<String> result = new ArrayList<String>();
        if (path == null || path.isEmpty()) {
            return result;
        }
        for (String segment : path.split("/")) {
            if (!segment.isEmpty()) {
                result.add(segment);
            }
        }
        return result;
    }

    private static String extractPathParamName(String segment) {
        if (segment == null || !segment.startsWith("{") || !segment.endsWith("}")) {
            return null;
        }
        String inner = segment.substring(1, segment.length() - 1);
        int colonIndex = inner.indexOf(':');
        if (colonIndex >= 0) {
            inner = inner.substring(0, colonIndex);
        }
        String sanitized = sanitize(inner);
        return FALLBACK_NAME.equals(sanitized) ? null : sanitized;
    }

    private static String deriveAction(String method, String trailingParam) {
        String action;
        if ("GET".equals(method)) {
            action = trailingParam == null ? "list" : "getBy" + capitalize(trailingParam);
        } else if ("POST".equals(method)) {
            action = trailingParam == null ? "create" : "createBy" + capitalize(trailingParam);
        } else if ("PUT".equals(method) || "PATCH".equals(method)) {
            action = trailingParam == null ? "update" : "updateBy" + capitalize(trailingParam);
        } else if ("DELETE".equals(method)) {
            action = trailingParam == null ? "delete" : "deleteBy" + capitalize(trailingParam);
        } else {
            action = method.toLowerCase(Locale.ROOT);
            if (trailingParam != null) {
                action = action + "By" + capitalize(trailingParam);
            }
        }
        return action;
    }

    private static String capitalize(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        String[] tokens = value.split("_");
        StringBuilder builder = new StringBuilder();
        for (String token : tokens) {
            if (token.isEmpty()) {
                continue;
            }
            builder.append(Character.toUpperCase(token.charAt(0)));
            if (token.length() > 1) {
                builder.append(token.substring(1));
            }
        }
        return builder.toString();
    }

    private static String join(List<String> parts, String delimiter) {
        if (parts == null || parts.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                builder.append(delimiter);
            }
            builder.append(parts.get(i));
        }
        return builder.toString();
    }
}
