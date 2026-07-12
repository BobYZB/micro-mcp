package io.micromcp.sdk;

import io.micromcp.adapter.AdapterConfig;
import io.micromcp.core.McpException;
import io.micromcp.server.McpServer;
import io.micromcp.server.McpServerBuilder;
import io.micromcp.transport.McpTransport;
import io.micromcp.transport.SecurityConfig;
import io.micromcp.transport.TransportConfig;
import io.micromcp.transport.sse.SseTransport;
import io.micromcp.transport.stdio.StdioTransport;
import io.micromcp.transport.streamablehttp.StreamableHttpTransport;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Embedded Java facade for creating and starting micro-mcp servers.
 */
public final class MicroMcp {

    private MicroMcp() {
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String serverName = "micro-mcp";
        private String serverVersion = "1.0.0";
        private McpTransport transport;
        private TransportConfig managedTransportConfig;
        private final SecurityConfig securityConfig = new SecurityConfig();
        private final AdapterConfig restConfig = new AdapterConfig();
        private boolean restConfigured = false;
        private final List<String> scanPackages = new ArrayList<String>();
        private final List<String> openApiSpecs = new ArrayList<String>();

        private Builder() {
        }

        public Builder serverName(String serverName) {
            this.serverName = serverName;
            return this;
        }

        public Builder serverVersion(String serverVersion) {
            this.serverVersion = serverVersion;
            return this;
        }

        public Builder transport(McpTransport transport) {
            if (transport == null) {
                throw new IllegalArgumentException("transport cannot be null");
            }
            this.transport = transport;
            this.managedTransportConfig = null;
            return this;
        }

        public Builder sseTransport(String host, int port) {
            TransportConfig config = new TransportConfig();
            config.setType("sse");
            config.setHost(host);
            config.setPort(port);
            applySecurity(config);
            this.managedTransportConfig = config;
            this.transport = new SseTransport(config);
            return this;
        }

        public Builder sseTransport(String host, int port, String basePath) {
            TransportConfig config = new TransportConfig();
            config.setType("sse");
            config.setHost(host);
            config.setPort(port);
            config.setBasePath(basePath);
            applySecurity(config);
            this.managedTransportConfig = config;
            this.transport = new SseTransport(config);
            return this;
        }

        public Builder streamableHttpTransport(String host, int port) {
            TransportConfig config = new TransportConfig();
            config.setType("streamable-http");
            config.setHost(host);
            config.setPort(port);
            applySecurity(config);
            this.managedTransportConfig = config;
            this.transport = new StreamableHttpTransport(config);
            return this;
        }

        public Builder streamableHttpTransport(String host, int port, String basePath) {
            TransportConfig config = new TransportConfig();
            config.setType("streamable-http");
            config.setHost(host);
            config.setPort(port);
            config.setBasePath(basePath);
            applySecurity(config);
            this.managedTransportConfig = config;
            this.transport = new StreamableHttpTransport(config);
            return this;
        }

        public Builder stdioTransport() {
            this.transport = new StdioTransport();
            this.managedTransportConfig = null;
            return this;
        }

        public Builder stdioTransport(InputStream input, OutputStream output) {
            this.transport = new StdioTransport(input, output);
            this.managedTransportConfig = null;
            return this;
        }

        public Builder bearerAuth(String token) {
            this.securityConfig.setEnabled(true);
            this.securityConfig.setBearerToken(token);
            if (managedTransportConfig != null) {
                applySecurity(managedTransportConfig);
            }
            return this;
        }

        public Builder allowedOrigins(List<String> origins) {
            this.securityConfig.setEnabled(true);
            this.securityConfig.setAllowedOrigins(origins);
            if (managedTransportConfig != null) {
                applySecurity(managedTransportConfig);
            }
            return this;
        }

        public Builder restBaseUrl(String baseUrl) {
            this.restConfig.setBaseUrl(baseUrl);
            this.restConfigured = true;
            return this;
        }

        public Builder restConnectTimeout(int millis) {
            this.restConfig.setConnectTimeout(millis);
            this.restConfigured = true;
            return this;
        }

        public Builder restReadTimeout(int millis) {
            this.restConfig.setReadTimeout(millis);
            this.restConfigured = true;
            return this;
        }

        public Builder scanPackage(String basePackage) {
            this.scanPackages.add(basePackage);
            return this;
        }

        public Builder openApiSpec(String specJson) {
            this.openApiSpecs.add(specJson);
            return this;
        }

        public McpServer build() {
            McpServerBuilder builder = McpServer.builder()
                    .serverName(serverName)
                    .serverVersion(serverVersion);

            if (transport == null) {
                sseTransport("127.0.0.1", 8080);
            }
            builder.transport(transport);

            if (restConfigured || !scanPackages.isEmpty() || !openApiSpecs.isEmpty()) {
                builder.restAdapter(restConfig);
            }
            for (String scanPackage : scanPackages) {
                builder.scanPackage(scanPackage);
            }
            for (String specJson : openApiSpecs) {
                builder.openApiSpec(specJson);
            }

            return builder.build();
        }

        private void applySecurity(TransportConfig config) {
            config.setSecurity(securityConfig);
        }

        public McpServer start() throws McpException {
            McpServer server = build();
            server.start();
            return server;
        }
    }
}
