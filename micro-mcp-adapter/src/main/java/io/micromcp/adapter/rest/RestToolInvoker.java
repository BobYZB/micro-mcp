package io.micromcp.adapter.rest;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import io.micromcp.adapter.AdapterConfig;
import io.micromcp.core.ContentItem;
import io.micromcp.core.InvocationContext;
import io.micromcp.core.ToolInvocationException;
import io.micromcp.core.ToolInvoker;
import io.micromcp.core.ToolResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.net.URLEncoder;

/**
 * Converts an MCP tool invocation into an HTTP request using {@link SimpleHttpClient}.
 */
public class RestToolInvoker implements ToolInvoker {

    private static final Logger log = LoggerFactory.getLogger(RestToolInvoker.class);
    private static final Gson GSON = new Gson();

    private final RestEndpointDescriptor descriptor;
    private final SimpleHttpClient httpClient;
    private final String baseUrl;

    public RestToolInvoker(RestEndpointDescriptor descriptor, AdapterConfig config) {
        this.descriptor = descriptor;
        this.baseUrl = config.getBaseUrl();
        this.httpClient = new SimpleHttpClient(
                config.getConnectTimeout(),
                config.getReadTimeout(),
                config.getDefaultHeaders());
    }

    public RestEndpointDescriptor getDescriptor() {
        return descriptor;
    }

    @Override
    public ToolResult invoke(Map<String, Object> arguments, InvocationContext ctx)
            throws ToolInvocationException {
        ctx.throwIfCancelled();
        reportProgress(ctx, 0.0, 4.0);

        // 1. Build path — substitute PATH parameters
        String path = descriptor.getPath();
        Map<String, Object> remainingArgs = new LinkedHashMap<String, Object>(arguments);
        Map<String, String> requestHeaders = new LinkedHashMap<String, String>();
        StringBuilder cookieHeader = new StringBuilder();

        for (RestParameter param : descriptor.getParameters()) {
            if (param.getLocation() == ParameterLocation.PATH) {
                Object value = remainingArgs.remove(param.getName());
                String strValue = value != null ? value.toString() : "";
                path = path.replace("{" + param.getName() + "}", encodePathSegment(strValue));
            }
        }
        ctx.throwIfCancelled();
        reportProgress(ctx, 1.0, 4.0);

        // 2. Build query string — append QUERY parameters
        StringBuilder queryString = new StringBuilder();
        for (RestParameter param : descriptor.getParameters()) {
            if (param.getLocation() == ParameterLocation.QUERY) {
                Object value = remainingArgs.remove(param.getName());
                if (value != null) {
                    if (queryString.length() > 0) {
                        queryString.append("&");
                    }
                    queryString.append(encodeQueryComponent(param.getName()))
                            .append("=")
                            .append(encodeQueryComponent(String.valueOf(value)));
                }
            }
        }

        String url = baseUrl + path;
        if (queryString.length() > 0) {
            url = url + (url.indexOf('?') >= 0 ? "&" : "?") + queryString;
        }
        ctx.throwIfCancelled();
        reportProgress(ctx, 2.0, 4.0);

        // 3. Build headers and cookies
        for (RestParameter param : descriptor.getParameters()) {
            if (param.getLocation() == ParameterLocation.HEADER) {
                Object value = remainingArgs.remove(param.getName());
                if (value != null) {
                    requestHeaders.put(param.getName(), String.valueOf(value));
                }
            } else if (param.getLocation() == ParameterLocation.COOKIE) {
                Object value = remainingArgs.remove(param.getName());
                if (value != null) {
                    if (cookieHeader.length() > 0) {
                        cookieHeader.append("; ");
                    }
                    cookieHeader.append(param.getName())
                            .append("=")
                            .append(encodeCookieValue(String.valueOf(value)));
                }
            }
        }
        if (cookieHeader.length() > 0) {
            requestHeaders.put("Cookie", cookieHeader.toString());
        }

        // 4. Build request body for POST/PUT/PATCH
        String requestBody = null;
        String contentType = null;
        RestRequestBody bodyDescriptor = descriptor.getRequestBody();
        boolean hasBody = bodyDescriptor != null
                && ("POST".equalsIgnoreCase(descriptor.getHttpMethod())
                || "PUT".equalsIgnoreCase(descriptor.getHttpMethod())
                || "PATCH".equalsIgnoreCase(descriptor.getHttpMethod()));

        if (hasBody) {
            contentType = bodyDescriptor.getContentType();
            // Build JSON body from remaining args
            if (bodyDescriptor.isFlatten()) {
                requestBody = buildJsonBody(remainingArgs);
            } else {
                Object body = remainingArgs.containsKey("body") ? remainingArgs.get("body") : remainingArgs;
                requestBody = buildJsonValue(body);
            }
        }
        ctx.throwIfCancelled();
        reportProgress(ctx, 3.0, 4.0);

        // 5. Execute HTTP request
        log.debug("Invoking {} {}", descriptor.getHttpMethod(), url);
        SimpleHttpClient.HttpResponse response = httpClient.execute(
                descriptor.getHttpMethod(), url, requestBody, contentType, requestHeaders);
        ctx.throwIfCancelled();

        // 6. Map HTTP response to ToolResult
        String responseText = serializeResponseBody(response.getBody());
        Map<String, Object> structuredContent = buildStructuredResponse(response);
        if (response.isSuccess()) {
            ToolResult result = ToolResult.of(Collections.singletonList(
                    ContentItem.text(responseText, response.getContentType())),
                    false,
                    structuredContent);
            reportProgress(ctx, 4.0, 4.0);
            return result;
        } else {
            String errorMsg = "HTTP " + response.getStatusCode() + ": " + responseText;
            ToolResult result = ToolResult.of(Collections.singletonList(
                    ContentItem.text(errorMsg, response.getContentType())),
                    true,
                    structuredContent);
            reportProgress(ctx, 4.0, 4.0);
            return result;
        }
    }

    private String buildJsonBody(Map<String, Object> args) {
        return GSON.toJson(args);
    }

    private String buildJsonValue(Object value) {
        return GSON.toJson(value);
    }

    private String serializeResponseBody(String body) {
        if (body == null || body.isEmpty()) {
            return "";
        }
        try {
            JsonElement parsed = JsonParser.parseString(body);
            return GSON.toJson(parsed);
        } catch (Exception e) {
            return body;
        }
    }

    private Map<String, Object> buildStructuredResponse(SimpleHttpClient.HttpResponse response) {
        Map<String, Object> structured = new LinkedHashMap<String, Object>();
        structured.put("statusCode", response.getStatusCode());
        if (response.getContentType() != null) {
            structured.put("contentType", response.getContentType());
        }
        if (!response.getHeaders().isEmpty()) {
            structured.put("headers", response.getHeaders());
        }
        structured.put("body", parseResponseBody(response.getBody()));
        return structured;
    }

    private Object parseResponseBody(String body) {
        if (body == null || body.isEmpty()) {
            return "";
        }
        try {
            JsonElement parsed = JsonParser.parseString(body);
            return GSON.fromJson(parsed, Object.class);
        } catch (Exception e) {
            return body;
        }
    }

    private String encodePathSegment(String value) throws ToolInvocationException {
        return encode(value).replace("+", "%20");
    }

    private String encodeQueryComponent(String value) throws ToolInvocationException {
        return encode(value);
    }

    private String encodeCookieValue(String value) throws ToolInvocationException {
        return encode(value);
    }

    private String encode(String value) throws ToolInvocationException {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (Exception e) {
            throw new ToolInvocationException("Failed to encode REST parameter", e);
        }
    }

    private void reportProgress(InvocationContext ctx, double progress, double total) {
        ctx.getReporter().report(progress, total);
    }
}
