package io.micromcp.server;

import io.micromcp.adapter.AdapterConfig;
import io.micromcp.config.McpConfigLoader;
import io.micromcp.config.McpServerConfig;
import io.micromcp.transport.SecurityConfig;
import io.micromcp.transport.TransportConfig;
import io.micromcp.transport.sse.SseTransport;
import io.micromcp.transport.stdio.StdioTransport;
import io.micromcp.transport.streamablehttp.StreamableHttpTransport;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;

/**
 * Standalone entry point for running micro-mcp from a properties file.
 */
public final class StandaloneMcpServer {

    private StandaloneMcpServer() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.err.println("Usage: micro-mcp <config.properties>");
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
        new CountDownLatch(1).await();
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

        if (!"sse".equalsIgnoreCase(transportConfig.getType())
                && !"streamable-http".equalsIgnoreCase(transportConfig.getType())
                && !"stdio".equalsIgnoreCase(transportConfig.getType())) {
            throw new IllegalArgumentException("Unsupported standalone transport: " + transportConfig.getType());
        }

        AdapterConfig adapterConfig = new AdapterConfig();
        adapterConfig.setBaseUrl(config.getRest().getBaseUrl());
        adapterConfig.setConnectTimeout(config.getRest().getConnectTimeout());
        adapterConfig.setReadTimeout(config.getRest().getReadTimeout());
        adapterConfig.setDefaultHeaders(config.getRest().getDefaultHeaders());

        McpServerBuilder builder = McpServer.builder()
                .serverName(config.getServer().getName())
                .serverVersion(config.getServer().getVersion())
                .transport(createTransport(transportConfig))
                .restAdapter(adapterConfig);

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

    private static io.micromcp.transport.McpTransport createTransport(TransportConfig config) {
        if ("stdio".equalsIgnoreCase(config.getType())) {
            return new StdioTransport();
        }
        if ("streamable-http".equalsIgnoreCase(config.getType())) {
            return new StreamableHttpTransport(config);
        }
        return new SseTransport(config);
    }
}
