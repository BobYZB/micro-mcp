package io.micromcp.server;

import io.micromcp.adapter.AdapterConfig;
import io.micromcp.config.McpConfigLoader;
import io.micromcp.config.McpServerConfig;
import io.micromcp.transport.SecurityConfig;
import io.micromcp.transport.TransportConfig;
import io.micromcp.transport.TransportRegistry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Standalone entry point for running micro-mcp from a properties, JSON, or YAML file.
 */
public final class StandaloneMcpServer {

    private StandaloneMcpServer() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.err.println("Usage: micro-mcp <config.(properties|json|yaml|yml)>");
            System.exit(2);
        }

        final McpServer server = buildFromFile(args[0]);
        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            @Override
            public void run() {
                server.stop();
            }
        }, "micro-mcp-shutdown"));

        server.start();
        // Keep the process alive while the transport is running. For stdio,
        // the transport sets itself to not-running on EOF so the process exits.
        while (server.isRunning()) {
            Thread.sleep(100);
        }
    }

    public static McpServer buildFromFile(String path) throws IOException {
        return buildFromConfig(McpConfigLoader.load(path));
    }

    public static McpServer buildFromProperties(Properties properties) throws IOException {
        return buildFromConfig(McpConfigLoader.fromProperties(properties));
    }

    public static McpServer buildFromConfig(McpServerConfig config) throws IOException {
        TransportConfig transportConfig = new TransportConfig();
        transportConfig.setType(config.getTransport().getType());
        transportConfig.setHost(config.getTransport().getHost());
        transportConfig.setPort(config.getTransport().getPort());
        transportConfig.setBasePath(config.getTransport().getBasePath());
        SecurityConfig securityConfig = new SecurityConfig();
        securityConfig.setEnabled(config.getSecurity().isEnabled());
        securityConfig.setBearerToken(config.getSecurity().getBearerToken());
        securityConfig.setAllowedOrigins(config.getSecurity().getAllowedOrigins());
        transportConfig.setSecurity(securityConfig);

        AdapterConfig adapterConfig = new AdapterConfig();
        adapterConfig.setBaseUrl(config.getRest().getBaseUrl());
        adapterConfig.setConnectTimeout(config.getRest().getConnectTimeout());
        adapterConfig.setReadTimeout(config.getRest().getReadTimeout());
        adapterConfig.setDefaultHeaders(config.getRest().getDefaultHeaders());

        SecurityConfig methodSecurityConfig = new SecurityConfig();
        methodSecurityConfig.setEnabled(config.getSecurity().isEnabled());
        methodSecurityConfig.setApiKeys(config.getSecurity().getApiKeys());
        methodSecurityConfig.setUserRoles(config.getSecurity().getUserRoles());
        methodSecurityConfig.setRolePermissions(config.getSecurity().getRolePermissions());
        methodSecurityConfig.setAcl(config.getSecurity().getAcl());
        methodSecurityConfig.setRateLimitEnabled(config.getSecurity().isRateLimitEnabled());
        methodSecurityConfig.setRateLimitMaxRequests(config.getSecurity().getRateLimitMaxRequests());
        methodSecurityConfig.setRateLimitWindowMs(config.getSecurity().getRateLimitWindowMs());
        methodSecurityConfig.setRateLimitKeyStrategy(config.getSecurity().getRateLimitKeyStrategy());

        McpServerBuilder builder = McpServer.builder()
                .serverName(config.getServer().getName())
                .serverVersion(config.getServer().getVersion())
                .protocolVersion(config.getServer().getProtocolVersion())
                .transport(TransportRegistry.create(transportConfig))
                .restAdapter(adapterConfig)
                .securityConfig(methodSecurityConfig);

        for (String scanPackage : config.getRest().getScanPackages()) {
            if (scanPackage != null && !scanPackage.trim().isEmpty()) {
                builder.scanPackage(scanPackage.trim());
            }
        }

        String openApiFile = config.getRest().getOpenApiFile();
        openApiFile = openApiFile != null ? openApiFile.trim() : "";
        if (!openApiFile.isEmpty()) {
            byte[] bytes = Files.readAllBytes(Paths.get(openApiFile));
            builder.openApiSpec(new String(bytes, StandardCharsets.UTF_8));
        }

        return builder.build();
    }
}
