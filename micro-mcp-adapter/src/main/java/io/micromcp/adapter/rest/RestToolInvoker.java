package io.micromcp.adapter.rest;

import io.micromcp.adapter.AdapterConfig;
import io.micromcp.core.ContentItem;
import io.micromcp.core.InvocationContext;
import io.micromcp.core.ToolInvocationException;
import io.micromcp.core.ToolInvoker;
import io.micromcp.core.ToolResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * Converts an MCP tool invocation into an HTTP request using {@link SimpleHttpClient}.
 */
public class RestToolInvoker implements ToolInvoker {

    private static final Logger log = LoggerFactory.getLogger(RestToolInvoker.class);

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

        // 1. Build path — substitute PATH parameters
        String path = descriptor.getPath();
        Map<String, Object> remainingArgs = new HashMap<String, Object>(arguments);

        for (RestParameter param : descriptor.getParameters()) {
            if (param.getLocation() == ParameterLocation.PATH) {
                Object value = remainingArgs.remove(param.getName());
                String strValue = value != null ? value.toString() : "";
                path = path.replace("{" + param.getName() + "}", strValue);
            }
        }

        // 2. Build query string — append QUERY parameters
        StringBuilder queryString = new StringBuilder();
        for (RestParameter param : descriptor.getParameters()) {
            if (param.getLocation() == ParameterLocation.QUERY) {
                Object value = remainingArgs.remove(param.getName());
                if (value != null) {
                    if (queryString.length() > 0) {
                        queryString.append("&");
                    }
                    queryString.append(param.getName()).append("=").append(value);
                }
            }
        }

        String url = baseUrl + path;
        if (queryString.length() > 0) {
            url = url + "?" + queryString;
        }

        // 3. Build request body for POST/PUT/PATCH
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
            requestBody = buildJsonBody(remainingArgs);
        }

        // 4. Execute HTTP request
        log.debug("Invoking {} {}", descriptor.getHttpMethod(), url);
        SimpleHttpClient.HttpResponse response = httpClient.execute(
                descriptor.getHttpMethod(), url, requestBody, contentType);

        // 5. Map HTTP response to ToolResult
        if (response.isSuccess()) {
            String body = response.getBody();
            return ToolResult.text(body != null ? body : "");
        } else {
            String errorMsg = "HTTP " + response.getStatusCode() + ": " + response.getBody();
            return ToolResult.error(errorMsg);
        }
    }

    private String buildJsonBody(Map<String, Object> args) {
        if (args.isEmpty()) {
            return "{}";
        }
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : args.entrySet()) {
            if (!first) sb.append(",");
            sb.append("\"").append(entry.getKey()).append("\":");
            Object val = entry.getValue();
            if (val instanceof String) {
                sb.append("\"").append(val).append("\"");
            } else {
                sb.append(val);
            }
            first = false;
        }
        sb.append("}");
        return sb.toString();
    }
}
