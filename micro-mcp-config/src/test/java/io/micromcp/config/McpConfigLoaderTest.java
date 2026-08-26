package io.micromcp.config;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class McpConfigLoaderTest {

    @Test
    public void testLoadsPropertiesConfig() {
        Properties properties = new Properties();
        properties.setProperty("server.name", "demo");
        properties.setProperty("server.version", "2.0.0");
        properties.setProperty("transport.type", "sse");
        properties.setProperty("transport.host", "127.0.0.1");
        properties.setProperty("transport.port", "9000");
        properties.setProperty("transport.basePath", "/api/mcp");
        properties.setProperty("rest.baseUrl", "http://localhost:8080");
        properties.setProperty("rest.scanPackages", "com.example.one, com.example.two");
        properties.setProperty("rest.openapi.file", "openapi.json");
        properties.setProperty("rest.connectTimeout", "100");
        properties.setProperty("rest.readTimeout", "200");
        properties.setProperty("security.enabled", "true");
        properties.setProperty("security.bearerToken", "secret");
        properties.setProperty("security.allowedOrigins", "https://a.example,https://b.example");

        McpServerConfig config = McpConfigLoader.fromProperties(properties);

        assertEquals("demo", config.getServer().getName());
        assertEquals("2.0.0", config.getServer().getVersion());
        assertEquals(9000, config.getTransport().getPort());
        assertEquals("/api/mcp", config.getTransport().getBasePath());
        assertEquals("http://localhost:8080", config.getRest().getBaseUrl());
        assertEquals(2, config.getRest().getScanPackages().size());
        assertEquals("openapi.json", config.getRest().getOpenApiFile());
        assertEquals(100, config.getRest().getConnectTimeout());
        assertEquals(200, config.getRest().getReadTimeout());
        assertTrue(config.getSecurity().isEnabled());
        assertEquals("secret", config.getSecurity().getBearerToken());
        assertEquals(2, config.getSecurity().getAllowedOrigins().size());
    }

    @Test
    public void testLoadsJsonConfig() throws Exception {
        String json = "{"
                + "\"server\":{\"name\":\"json-demo\",\"version\":\"3.0.0\"},"
                + "\"transport\":{\"type\":\"sse\",\"host\":\"127.0.0.1\",\"port\":7000,\"basePath\":\"/mcp\"},"
                + "\"rest\":{\"baseUrl\":\"http://localhost:8081\",\"scanPackages\":[\"com.example\"],\"connectTimeout\":300},"
                + "\"security\":{\"enabled\":true,\"allowedOrigins\":[\"https://example.com\"]}"
                + "}";

        McpServerConfig config = McpConfigLoader.fromJson(
                new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));

        assertEquals("json-demo", config.getServer().getName());
        assertEquals(7000, config.getTransport().getPort());
        assertEquals("http://localhost:8081", config.getRest().getBaseUrl());
        assertEquals("com.example", config.getRest().getScanPackages().get(0));
        assertEquals(300, config.getRest().getConnectTimeout());
        assertTrue(config.getSecurity().isEnabled());
        assertEquals("https://example.com", config.getSecurity().getAllowedOrigins().get(0));
    }

    @Test
    public void testSystemPropertyOverridesStringAndIntValues() {
        setSystemProperty("micro-mcp.server.name", "sys-name");
        setSystemProperty("micro-mcp.transport.port", "9090");
        try {
            McpServerConfig config = McpConfigLoader.fromProperties(new Properties());
            assertEquals("sys-name", config.getServer().getName());
            assertEquals(9090, config.getTransport().getPort());
        } finally {
            clearSystemProperty("micro-mcp.server.name");
            clearSystemProperty("micro-mcp.transport.port");
        }
    }

    @Test
    public void testSystemPropertyOverridesBooleanAndListValues() {
        setSystemProperty("micro-mcp.security.enabled", "true");
        setSystemProperty("micro-mcp.rest.scanPackages", "pkg.one, pkg.two");
        try {
            McpServerConfig config = McpConfigLoader.fromProperties(new Properties());
            assertTrue(config.getSecurity().isEnabled());
            List<String> packages = config.getRest().getScanPackages();
            assertEquals(2, packages.size());
            assertEquals("pkg.one", packages.get(0));
            assertEquals("pkg.two", packages.get(1));
        } finally {
            clearSystemProperty("micro-mcp.security.enabled");
            clearSystemProperty("micro-mcp.rest.scanPackages");
        }
    }

    @Test
    public void testSystemPropertyOverridesLongValue() {
        setSystemProperty("micro-mcp.security.rateLimitWindowMs", "12345");
        try {
            McpServerConfig config = McpConfigLoader.fromProperties(new Properties());
            assertEquals(12345L, config.getSecurity().getRateLimitWindowMs());
        } finally {
            clearSystemProperty("micro-mcp.security.rateLimitWindowMs");
        }
    }

    @Test
    public void testSystemPropertyOverrideAppliesAfterJsonLoad() throws Exception {
        setSystemProperty("micro-mcp.transport.host", "0.0.0.0");
        try {
            String json = "{\"transport\":{\"host\":\"127.0.0.1\",\"port\":8080}}";
            McpServerConfig config = McpConfigLoader.fromJson(
                    new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
            assertEquals("0.0.0.0", config.getTransport().getHost());
            assertEquals(8080, config.getTransport().getPort());
        } finally {
            clearSystemProperty("micro-mcp.transport.host");
        }
    }

    @Test
    public void testUnknownSystemPropertyIsIgnored() {
        setSystemProperty("micro-mcp.unknown.field", "value");
        try {
            McpServerConfig config = McpConfigLoader.fromProperties(new Properties());
            assertEquals("micro-mcp", config.getServer().getName());
        } finally {
            clearSystemProperty("micro-mcp.unknown.field");
        }
    }

    // --- YAML ---

    @Test
    public void testLoadsYamlConfig() throws Exception {
        String yaml = "server:\n"
                + "  name: yaml-demo\n"
                + "  version: 4.0.0\n"
                + "transport:\n"
                + "  type: sse\n"
                + "  host: 127.0.0.1\n"
                + "  port: 7001\n"
                + "  basePath: /api/mcp\n"
                + "rest:\n"
                + "  baseUrl: http://localhost:8082\n"
                + "  scanPackages:\n"
                + "    - com.example.one\n"
                + "    - com.example.two\n"
                + "  openApiFile: openapi.yaml\n"
                + "  defaultHeaders:\n"
                + "    Authorization: Bearer token\n"
                + "    X-Env: prod\n"
                + "  connectTimeout: 300\n"
                + "  readTimeout: 400\n"
                + "security:\n"
                + "  enabled: true\n"
                + "  bearerToken: secret\n"
                + "  allowedOrigins:\n"
                + "    - https://example.com\n";

        McpServerConfig config = McpConfigLoader.fromYaml(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));

        assertEquals("yaml-demo", config.getServer().getName());
        assertEquals("4.0.0", config.getServer().getVersion());
        assertEquals("sse", config.getTransport().getType());
        assertEquals("127.0.0.1", config.getTransport().getHost());
        assertEquals(7001, config.getTransport().getPort());
        assertEquals("/api/mcp", config.getTransport().getBasePath());
        assertEquals("http://localhost:8082", config.getRest().getBaseUrl());
        assertEquals(2, config.getRest().getScanPackages().size());
        assertEquals("com.example.one", config.getRest().getScanPackages().get(0));
        assertEquals("com.example.two", config.getRest().getScanPackages().get(1));
        assertEquals("openapi.yaml", config.getRest().getOpenApiFile());
        assertEquals(2, config.getRest().getDefaultHeaders().size());
        assertEquals("Bearer token", config.getRest().getDefaultHeaders().get("Authorization"));
        assertEquals("prod", config.getRest().getDefaultHeaders().get("X-Env"));
        assertEquals(300, config.getRest().getConnectTimeout());
        assertEquals(400, config.getRest().getReadTimeout());
        assertTrue(config.getSecurity().isEnabled());
        assertEquals("secret", config.getSecurity().getBearerToken());
        assertEquals(1, config.getSecurity().getAllowedOrigins().size());
        assertEquals("https://example.com", config.getSecurity().getAllowedOrigins().get(0));
    }

    @Test
    public void testYamlPreservesDefaults() throws Exception {
        String yaml = "server:\n"
                + "  name: partial\n";

        McpServerConfig config = McpConfigLoader.fromYaml(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));

        assertEquals("partial", config.getServer().getName());
        assertEquals("1.0.0", config.getServer().getVersion());
        assertEquals("sse", config.getTransport().getType());
        assertEquals("127.0.0.1", config.getTransport().getHost());
        assertEquals(8080, config.getTransport().getPort());
        assertEquals("/mcp", config.getTransport().getBasePath());
        assertEquals("", config.getRest().getBaseUrl());
        assertEquals(0, config.getRest().getScanPackages().size());
        assertEquals(0, config.getRest().getDefaultHeaders().size());
        assertEquals(5000, config.getRest().getConnectTimeout());
        assertEquals(30000, config.getRest().getReadTimeout());
        assertFalse(config.getSecurity().isEnabled());
        assertEquals("", config.getSecurity().getBearerToken());
        assertEquals(0, config.getSecurity().getAllowedOrigins().size());
    }

    @Test
    public void testYamlEmptyDocument() throws Exception {
        McpServerConfig empty = McpConfigLoader.fromYaml(
                new ByteArrayInputStream("".getBytes(StandardCharsets.UTF_8)));
        assertNotNull(empty);
        assertEquals("micro-mcp", empty.getServer().getName());

        McpServerConfig commentOnly = McpConfigLoader.fromYaml(
                new ByteArrayInputStream("# nothing here".getBytes(StandardCharsets.UTF_8)));
        assertNotNull(commentOnly);
        assertEquals(8080, commentOnly.getTransport().getPort());
    }

    @Test
    public void testYamlDefaultHeadersMap() throws Exception {
        String yaml = "rest:\n"
                + "  defaultHeaders:\n"
                + "    Authorization: Bearer token\n"
                + "    X-Env: prod\n";

        McpServerConfig config = McpConfigLoader.fromYaml(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));

        assertEquals(2, config.getRest().getDefaultHeaders().size());
        assertEquals("Bearer token", config.getRest().getDefaultHeaders().get("Authorization"));
        assertEquals("prod", config.getRest().getDefaultHeaders().get("X-Env"));
    }

    @Test
    public void testYamlLists() throws Exception {
        String yaml = "rest:\n"
                + "  scanPackages: [a.b, c.d]\n"
                + "security:\n"
                + "  allowedOrigins:\n"
                + "    - https://a.com\n"
                + "    - https://b.com\n";

        McpServerConfig config = McpConfigLoader.fromYaml(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));

        List<String> scanPackages = config.getRest().getScanPackages();
        assertEquals(2, scanPackages.size());
        assertEquals("a.b", scanPackages.get(0));
        assertEquals("c.d", scanPackages.get(1));

        List<String> origins = config.getSecurity().getAllowedOrigins();
        assertEquals(2, origins.size());
        assertEquals("https://a.com", origins.get(0));
        assertEquals("https://b.com", origins.get(1));
    }

    @Test
    public void testYamlProtocolVersionIsNotCorrupted() throws Exception {
        String yaml = "server:\n"
                + "  protocolVersion: 2026-07-28\n";

        McpServerConfig config = McpConfigLoader.fromYaml(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));

        assertEquals("2026-07-28", config.getServer().getProtocolVersion());
    }

    @Test
    public void testYamlLegacyProtocolVersionIsNotCorrupted() throws Exception {
        String yaml = "server:\n"
                + "  protocolVersion: 2025-11-25\n";

        McpServerConfig config = McpConfigLoader.fromYaml(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));

        assertEquals("2025-11-25", config.getServer().getProtocolVersion());
    }

    @Test
    public void testYamlUnknownKeysIgnored() throws Exception {
        String yaml = "server:\n"
                + "  name: known\n"
                + "unknown:\n"
                + "  foo: bar\n";

        McpServerConfig config = McpConfigLoader.fromYaml(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));

        assertEquals("known", config.getServer().getName());
        assertEquals("sse", config.getTransport().getType());
    }

    @Test
    public void testYamlSystemPropertyOverride() throws Exception {
        setSystemProperty("micro-mcp.transport.host", "0.0.0.0");
        try {
            String yaml = "transport:\n"
                    + "  host: 127.0.0.1\n"
                    + "  port: 8080\n";
            McpServerConfig config = McpConfigLoader.fromYaml(
                    new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
            assertEquals("0.0.0.0", config.getTransport().getHost());
            assertEquals(8080, config.getTransport().getPort());
        } finally {
            clearSystemProperty("micro-mcp.transport.host");
        }
    }

    @Test(expected = IOException.class)
    public void testYamlNonMappingRootFails() throws Exception {
        String yaml = "- a\n- b\n";
        McpServerConfig config = McpConfigLoader.fromYaml(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    public void testLoadDispatchesYaml() throws Exception {
        Path yamlFile = Files.createTempFile("config", ".yaml");
        try {
            String yaml = "server:\n"
                    + "  name: load-yaml\n";
            Files.write(yamlFile, yaml.getBytes(StandardCharsets.UTF_8));

            McpServerConfig config = McpConfigLoader.load(yamlFile.toString());

            assertEquals("load-yaml", config.getServer().getName());
        } finally {
            Files.deleteIfExists(yamlFile);
        }
    }

    @Test
    public void testLoadDispatchesYml() throws Exception {
        Path ymlFile = Files.createTempFile("config", ".yml");
        try {
            String yaml = "server:\n"
                    + "  name: load-yml\n";
            Files.write(ymlFile, yaml.getBytes(StandardCharsets.UTF_8));

            McpServerConfig config = McpConfigLoader.load(ymlFile.toString());

            assertEquals("load-yml", config.getServer().getName());
        } finally {
            Files.deleteIfExists(ymlFile);
        }
    }

    private void setSystemProperty(String key, String value) {
        System.setProperty(key, value);
    }

    private void clearSystemProperty(String key) {
        System.clearProperty(key);
    }
}
