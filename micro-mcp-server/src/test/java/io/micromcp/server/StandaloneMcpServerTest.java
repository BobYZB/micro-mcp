package io.micromcp.server;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.Assert.assertNotNull;

public class StandaloneMcpServerTest {

    @Test
    public void testBuildFromPropertiesScansPackages() throws Exception {
        Properties properties = baseProperties();
        properties.setProperty("rest.scanPackages", "io.micromcp.server.fixture");

        McpServer server = StandaloneMcpServer.buildFromProperties(properties);

        assertNotNull(server.getRegistry().getTool("users_get"));
    }

    @Test
    public void testBuildFromPropertiesRegistersOpenApiFile() throws Exception {
        Path spec = Files.createTempFile("micro-mcp-openapi", ".json");
        Files.write(spec, openApiSpec().getBytes(StandardCharsets.UTF_8));
        Properties properties = baseProperties();
        properties.setProperty("rest.openapi.file", spec.toString());

        McpServer server = StandaloneMcpServer.buildFromProperties(properties);

        assertNotNull(server.getRegistry().getTool("healthCheck"));
    }

    @Test
    public void testBuildFromJsonFile() throws Exception {
        Path config = Files.createTempFile("micro-mcp-config", ".json");
        String json = "{"
                + "\"transport\":{\"type\":\"sse\",\"host\":\"127.0.0.1\",\"port\":0},"
                + "\"rest\":{\"baseUrl\":\"http://localhost:8080\",\"scanPackages\":[\"io.micromcp.server.fixture\"]}"
                + "}";
        Files.write(config, json.getBytes(StandardCharsets.UTF_8));

        McpServer server = StandaloneMcpServer.buildFromFile(config.toString());

        assertNotNull(server.getRegistry().getTool("users_get"));
    }

    @Test
    public void testBuildSupportsStreamableHttpTransport() throws Exception {
        Properties properties = baseProperties();
        properties.setProperty("transport.type", "streamable-http");

        McpServer server = StandaloneMcpServer.buildFromProperties(properties);
        server.start();
        try {
            assertNotNull(server);
        } finally {
            server.stop();
        }
    }

    @Test
    public void testBuildSupportsStdioTransport() throws Exception {
        Properties properties = baseProperties();
        properties.setProperty("transport.type", "stdio");

        McpServer server = StandaloneMcpServer.buildFromProperties(properties);

        assertNotNull(server);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testBuildFromPropertiesRejectsUnsupportedTransport() throws Exception {
        Properties properties = baseProperties();
        properties.setProperty("transport.type", "websocket");

        StandaloneMcpServer.buildFromProperties(properties);
    }

    private Properties baseProperties() {
        Properties properties = new Properties();
        properties.setProperty("transport.type", "sse");
        properties.setProperty("transport.host", "127.0.0.1");
        properties.setProperty("transport.port", "0");
        properties.setProperty("rest.baseUrl", "http://localhost:8080");
        return properties;
    }

    private String openApiSpec() {
        return "{\"openapi\":\"3.0.3\",\"paths\":{\"/health\":{\"get\":{\"operationId\":\"healthCheck\"}}}}";
    }
}
