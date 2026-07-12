package io.micromcp.server;

import io.micromcp.adapter.AdapterConfig;
import io.micromcp.transport.TransportConfig;
import io.micromcp.transport.sse.SseTransport;

import java.io.FileInputStream;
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
        Properties properties = new Properties();
        FileInputStream input = new FileInputStream(path);
        try {
            properties.load(input);
        } finally {
            input.close();
        }
        return buildFromProperties(properties);
    }

    public static McpServer buildFromProperties(Properties properties) throws IOException {
        TransportConfig transportConfig = new TransportConfig();
        transportConfig.setType(properties.getProperty("transport.type", "sse"));
        transportConfig.setHost(properties.getProperty("transport.host", "127.0.0.1"));
        transportConfig.setPort(integer(properties, "transport.port", 8080));
        transportConfig.setBasePath(properties.getProperty("transport.basePath", "/mcp"));

        if (!"sse".equalsIgnoreCase(transportConfig.getType())) {
            throw new IllegalArgumentException("Unsupported standalone transport: " + transportConfig.getType());
        }

        AdapterConfig adapterConfig = new AdapterConfig();
        adapterConfig.setBaseUrl(properties.getProperty("rest.baseUrl", ""));
        adapterConfig.setConnectTimeout(integer(properties, "rest.connectTimeout", adapterConfig.getConnectTimeout()));
        adapterConfig.setReadTimeout(integer(properties, "rest.readTimeout", adapterConfig.getReadTimeout()));

        McpServerBuilder builder = McpServer.builder()
                .serverName(properties.getProperty("server.name", "micro-mcp"))
                .serverVersion(properties.getProperty("server.version", "1.0.0"))
                .transport(new SseTransport(transportConfig))
                .restAdapter(adapterConfig);

        String scanPackages = properties.getProperty("rest.scanPackages", "");
        for (String scanPackage : scanPackages.split(",")) {
            String value = scanPackage.trim();
            if (!value.isEmpty()) {
                builder.scanPackage(value);
            }
        }

        String openApiFile = properties.getProperty("rest.openapi.file", "").trim();
        if (!openApiFile.isEmpty()) {
            byte[] bytes = Files.readAllBytes(Paths.get(openApiFile));
            builder.openApiSpec(new String(bytes, StandardCharsets.UTF_8));
        }

        return builder.build();
    }

    private static int integer(Properties properties, String key, int defaultValue) {
        String value = properties.getProperty(key);
        return value == null || value.trim().isEmpty()
                ? defaultValue
                : Integer.parseInt(value.trim());
    }
}
