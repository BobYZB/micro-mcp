package io.micromcp.config;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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

    private void setSystemProperty(String key, String value) {
        System.setProperty(key, value);
    }

    private void clearSystemProperty(String key) {
        System.clearProperty(key);
    }
}
