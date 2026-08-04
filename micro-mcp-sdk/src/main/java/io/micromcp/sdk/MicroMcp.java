package io.micromcp.sdk;

import io.micromcp.adapter.AdapterConfig;
import io.micromcp.core.McpException;
import io.micromcp.server.McpServer;
import io.micromcp.server.McpServerBuilder;
import io.micromcp.transport.McpTransport;
import io.micromcp.transport.SecurityConfig;
import io.micromcp.transport.TransportConfig;
import io.micromcp.transport.TransportRegistry;
import io.micromcp.transport.stdio.StdioTransport;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
        private String protocolVersion = io.micromcp.core.ProtocolVersion.DEFAULT_MODERN.getValue();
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

        /**
         * Set the default/advertised MCP protocol version. Defaults to the modern
         * protocol version (2026-07-28).
         */
        public Builder protocolVersion(String protocolVersion) {
            if (protocolVersion == null || protocolVersion.isEmpty()) {
                throw new IllegalArgumentException("protocolVersion cannot be null or empty");
            }
            this.protocolVersion = protocolVersion;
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

        /**
         * Select a transport by type using the SPI registry.
         *
         * @param type   the transport type identifier (e.g. "sse", "stdio", "streamable-http")
         * @param config transport configuration; the type field is overwritten with {@code type}
         */
        public Builder transport(String type, TransportConfig config) {
            if (type == null || type.trim().isEmpty()) {
                throw new IllegalArgumentException("transport type cannot be null or empty");
            }
            if (config == null) {
                throw new IllegalArgumentException("TransportConfig cannot be null");
            }
            TransportConfig effective = new TransportConfig();
            effective.setType(type);
            effective.setHost(config.getHost());
            effective.setPort(config.getPort());
            effective.setBasePath(config.getBasePath());
            applySecurity(effective);
            this.managedTransportConfig = effective;
            this.transport = TransportRegistry.create(effective);
            return this;
        }

        public Builder sseTransport(String host, int port) {
            TransportConfig config = new TransportConfig();
            config.setType("sse");
            config.setHost(host);
            config.setPort(port);
            applySecurity(config);
            this.managedTransportConfig = config;
            this.transport = TransportRegistry.create(config);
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
            this.transport = TransportRegistry.create(config);
            return this;
        }

        public Builder streamableHttpTransport(String host, int port) {
            TransportConfig config = new TransportConfig();
            config.setType("streamable-http");
            config.setHost(host);
            config.setPort(port);
            applySecurity(config);
            this.managedTransportConfig = config;
            this.transport = TransportRegistry.create(config);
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
            this.transport = TransportRegistry.create(config);
            return this;
        }

        public Builder stdioTransport() {
            TransportConfig config = new TransportConfig();
            config.setType("stdio");
            this.transport = TransportRegistry.create(config);
            this.managedTransportConfig = null;
            return this;
        }

        public Builder stdioTransport(InputStream input, OutputStream output) {
            this.transport = new StdioTransport(input, output);
            this.managedTransportConfig = null;
            return this;
        }

        public Builder webSocketTransport(String host, int port) {
            TransportConfig config = new TransportConfig();
            config.setType("websocket");
            config.setHost(host);
            config.setPort(port);
            applySecurity(config);
            this.managedTransportConfig = config;
            this.transport = TransportRegistry.create(config);
            return this;
        }

        public Builder webSocketTransport(String host, int port, String basePath) {
            TransportConfig config = new TransportConfig();
            config.setType("websocket");
            config.setHost(host);
            config.setPort(port);
            config.setBasePath(basePath);
            applySecurity(config);
            this.managedTransportConfig = config;
            this.transport = TransportRegistry.create(config);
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

        /**
         * Register an API key for method-level authentication. The key itself
         * is used as the principal name.
         */
        public Builder apiKey(String apiKey) {
            return apiKey(apiKey, apiKey);
        }

        /**
         * Register an API key and map it to a principal for method-level
         * authentication and authorization.
         */
        public Builder apiKey(String apiKey, String principal) {
            if (apiKey == null || apiKey.isEmpty()) {
                throw new IllegalArgumentException("apiKey cannot be null or empty");
            }
            if (principal == null || principal.isEmpty()) {
                throw new IllegalArgumentException("principal cannot be null or empty");
            }
            this.securityConfig.setEnabled(true);
            this.securityConfig.getApiKeys().put(apiKey, principal);
            return this;
        }

        /**
         * Assign roles to a principal for method-level authorization.
         */
        public Builder userRole(String principal, List<String> roles) {
            if (principal == null || principal.isEmpty()) {
                throw new IllegalArgumentException("principal cannot be null or empty");
            }
            this.securityConfig.setEnabled(true);
            this.securityConfig.getUserRoles().put(principal,
                    roles != null ? new ArrayList<String>(roles) : new ArrayList<String>());
            return this;
        }

        /**
         * Grant permissions to a role for method-level authorization.
         */
        public Builder rolePermission(String role, List<String> permissions) {
            if (role == null || role.isEmpty()) {
                throw new IllegalArgumentException("role cannot be null or empty");
            }
            this.securityConfig.setEnabled(true);
            this.securityConfig.getRolePermissions().put(role,
                    permissions != null ? new ArrayList<String>(permissions) : new ArrayList<String>());
            return this;
        }

        /**
         * Add a direct access-control entry for a principal.
         */
        public Builder acl(String principal, List<String> permissions) {
            if (principal == null || principal.isEmpty()) {
                throw new IllegalArgumentException("principal cannot be null or empty");
            }
            this.securityConfig.setEnabled(true);
            this.securityConfig.getAcl().put(principal,
                    permissions != null ? new ArrayList<String>(permissions) : new ArrayList<String>());
            return this;
        }

        /**
         * Enable and configure method-level rate limiting.
         */
        public Builder rateLimit(int maxRequests, long windowMs, String keyStrategy) {
            if (maxRequests <= 0) {
                throw new IllegalArgumentException("maxRequests must be greater than 0");
            }
            if (windowMs <= 0) {
                throw new IllegalArgumentException("windowMs must be greater than 0");
            }
            this.securityConfig.setEnabled(true);
            this.securityConfig.setRateLimitEnabled(true);
            this.securityConfig.setRateLimitMaxRequests(maxRequests);
            this.securityConfig.setRateLimitWindowMs(windowMs);
            this.securityConfig.setRateLimitKeyStrategy(keyStrategy);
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
                    .serverVersion(serverVersion)
                    .protocolVersion(protocolVersion);

            if (transport == null) {
                sseTransport("127.0.0.1", 8080);
            }
            builder.transport(transport);

            if (restConfigured || !scanPackages.isEmpty() || !openApiSpecs.isEmpty()) {
                builder.restAdapter(restConfig);
            }
            builder.securityConfig(securityConfig);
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
