package io.micromcp.adapter.rest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;

/**
 * Lightweight HTTP client based on {@link HttpURLConnection}.
 */
public class SimpleHttpClient {

    private static final Logger log = LoggerFactory.getLogger(SimpleHttpClient.class);

    private final int connectTimeout;
    private final int readTimeout;
    private final Map<String, String> defaultHeaders;

    public SimpleHttpClient(int connectTimeout, int readTimeout,
                            Map<String, String> defaultHeaders) {
        this.connectTimeout = connectTimeout;
        this.readTimeout = readTimeout;
        this.defaultHeaders = defaultHeaders;
    }

    /**
     * Execute an HTTP request and return the response.
     *
     * @param method      HTTP method (GET, POST, PUT, DELETE)
     * @param url         full request URL
     * @param requestBody request body (null for GET/DELETE)
     * @param contentType content type of the request body
     * @return HTTP response
     */
    public HttpResponse execute(String method, String url, String requestBody,
                                String contentType) {
        return execute(method, url, requestBody, contentType, null);
    }

    public HttpResponse execute(String method, String url, String requestBody,
                                String contentType, Map<String, String> requestHeaders) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(connectTimeout);
            conn.setReadTimeout(readTimeout);

            // Apply default headers
            for (Map.Entry<String, String> entry : defaultHeaders.entrySet()) {
                conn.setRequestProperty(entry.getKey(), entry.getValue());
            }
            if (requestHeaders != null) {
                for (Map.Entry<String, String> entry : requestHeaders.entrySet()) {
                    conn.setRequestProperty(entry.getKey(), entry.getValue());
                }
            }

            // Send body for POST/PUT/PATCH
            if (requestBody != null && !requestBody.isEmpty()) {
                conn.setDoOutput(true);
                if (contentType != null) {
                    conn.setRequestProperty("Content-Type", contentType);
                }
                byte[] bodyBytes = requestBody.getBytes("UTF-8");
                conn.setRequestProperty("Content-Length", String.valueOf(bodyBytes.length));
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(bodyBytes);
                }
            }

            int statusCode = conn.getResponseCode();
            StringBuilder sb = new StringBuilder();
            boolean isError = statusCode >= 400;

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    isError ? conn.getErrorStream() : conn.getInputStream(), "UTF-8"))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
            }

            return new HttpResponse(statusCode, sb.toString().trim());
        } catch (Exception e) {
            log.error("HTTP {} {} failed: {}", method, url, e.getMessage());
            return new HttpResponse(-1, e.getMessage());
        }
    }

    /**
     * Simple HTTP response container.
     */
    public static final class HttpResponse {
        private final int statusCode;
        private final String body;

        public HttpResponse(int statusCode, String body) {
            this.statusCode = statusCode;
            this.body = body;
        }

        public int getStatusCode() {
            return statusCode;
        }

        public String getBody() {
            return body;
        }

        public boolean isSuccess() {
            return statusCode >= 200 && statusCode < 300;
        }
    }
}
