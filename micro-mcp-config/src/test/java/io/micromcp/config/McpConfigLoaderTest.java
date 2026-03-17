package io.micromcp.config;

import org.junit.After;
import org.junit.Test;

import static org.junit.Assert.*;

public class McpConfigLoaderTest {

    @After
    public void clearSystemProperties() {
        System.clearProperty("micro-mcp.transport.port");
        System.clearProperty("micro-mcp.transport.type");
        System.clearProperty("micro-mcp.transport.host");
        System.clearProperty("micro-mcp.transport.basePath");
        System.clearProperty("micro-mcp.security.enabled");
    }

    // --- 默认值 ---

    @Test
    public void testDefaultTransportType() {
        TransportConfig t = new TransportConfig();
        assertEquals("sse", t.getType());
    }

    @Test
    public void testDefaultTransportPort() {
        TransportConfig t = new TransportConfig();
        assertEquals(8080, t.getPort());
    }

    @Test
    public void testDefaultTransportBasePath() {
        TransportConfig t = new TransportConfig();
        assertEquals("/mcp", t.getBasePath());
    }

    @Test
    public void testDefaultTransportHost() {
        TransportConfig t = new TransportConfig();
        assertEquals("0.0.0.0", t.getHost());
    }

    @Test
    public void testDefaultScannerRecursive() {
        ScannerConfig s = new ScannerConfig();
        assertTrue(s.isRecursive());
    }

    @Test
    public void testDefaultSecurityDisabled() {
        SecurityConfig s = new SecurityConfig();
        assertFalse(s.isEnabled());
    }

    @Test
    public void testDefaultAdapterConnectTimeout() {
        AdapterConfig a = new AdapterConfig();
        assertEquals(5000, a.getConnectTimeout());
    }

    @Test
    public void testDefaultAdapterReadTimeout() {
        AdapterConfig a = new AdapterConfig();
        assertEquals(10000, a.getReadTimeout());
    }

    @Test
    public void testDefaultAdapterProtocol() {
        AdapterConfig a = new AdapterConfig();
        assertEquals("rest", a.getProtocol());
    }

    // --- loadFromClasspath 无配置文件时返回默认值 ---

    @Test
    public void testLoadFromClasspathReturnsNonNull() {
        McpConfigLoader loader = new McpConfigLoader();
        McpServerConfig config = loader.loadFromClasspath();
        assertNotNull(config);
    }

    @Test
    public void testLoadFromClasspathHasTransport() {
        McpConfigLoader loader = new McpConfigLoader();
        McpServerConfig config = loader.loadFromClasspath();
        assertNotNull(config.getTransport());
    }

    @Test
    public void testLoadFromClasspathHasScanner() {
        McpConfigLoader loader = new McpConfigLoader();
        McpServerConfig config = loader.loadFromClasspath();
        assertNotNull(config.getScanner());
    }

    @Test
    public void testLoadFromClasspathHasSecurity() {
        McpConfigLoader loader = new McpConfigLoader();
        McpServerConfig config = loader.loadFromClasspath();
        assertNotNull(config.getSecurity());
    }

    // --- YAML 解析 ---

    @Test
    public void testYamlParsesServerName() throws Exception {
        McpConfigLoader loader = new McpConfigLoader();
        String path = getClass().getClassLoader().getResource("micro-mcp.yml").getPath();
        McpServerConfig config = loader.load(path);
        assertNotNull(config.getServer());
        assertEquals("test-server", config.getServer().getName());
    }

    @Test
    public void testYamlParsesServerVersion() throws Exception {
        McpConfigLoader loader = new McpConfigLoader();
        String path = getClass().getClassLoader().getResource("micro-mcp.yml").getPath();
        McpServerConfig config = loader.load(path);
        assertEquals("1.2.3", config.getServer().getVersion());
    }

    @Test
    public void testYamlParsesTransportPort() throws Exception {
        McpConfigLoader loader = new McpConfigLoader();
        String path = getClass().getClassLoader().getResource("micro-mcp.yml").getPath();
        McpServerConfig config = loader.load(path);
        assertEquals(9090, config.getTransport().getPort());
    }

    @Test
    public void testYamlParsesTransportType() throws Exception {
        McpConfigLoader loader = new McpConfigLoader();
        String path = getClass().getClassLoader().getResource("micro-mcp.yml").getPath();
        McpServerConfig config = loader.load(path);
        assertEquals("sse", config.getTransport().getType());
    }

    @Test
    public void testYamlParsesTransportHost() throws Exception {
        McpConfigLoader loader = new McpConfigLoader();
        String path = getClass().getClassLoader().getResource("micro-mcp.yml").getPath();
        McpServerConfig config = loader.load(path);
        assertEquals("127.0.0.1", config.getTransport().getHost());
    }

    @Test
    public void testYamlParsesScannerRecursiveFalse() throws Exception {
        McpConfigLoader loader = new McpConfigLoader();
        String path = getClass().getClassLoader().getResource("micro-mcp.yml").getPath();
        McpServerConfig config = loader.load(path);
        assertFalse(config.getScanner().isRecursive());
    }

    @Test
    public void testYamlParsesSecurityEnabled() throws Exception {
        McpConfigLoader loader = new McpConfigLoader();
        String path = getClass().getClassLoader().getResource("micro-mcp.yml").getPath();
        McpServerConfig config = loader.load(path);
        assertTrue(config.getSecurity().isEnabled());
    }

    @Test
    public void testYamlParsesAdapters() throws Exception {
        McpConfigLoader loader = new McpConfigLoader();
        String path = getClass().getClassLoader().getResource("micro-mcp.yml").getPath();
        McpServerConfig config = loader.load(path);
        assertNotNull(config.getAdapters());
        assertEquals(1, config.getAdapters().size());
        assertEquals("rest", config.getAdapters().get(0).getProtocol());
        assertEquals("http://localhost:8080", config.getAdapters().get(0).getBaseUrl());
    }

    @Test
    public void testYamlParsesAdapterTimeouts() throws Exception {
        McpConfigLoader loader = new McpConfigLoader();
        String path = getClass().getClassLoader().getResource("micro-mcp.yml").getPath();
        McpServerConfig config = loader.load(path);
        assertEquals(3000, config.getAdapters().get(0).getConnectTimeout());
        assertEquals(6000, config.getAdapters().get(0).getReadTimeout());
    }

    @Test
    public void testLoadNonExistentFileThrows() {
        McpConfigLoader loader = new McpConfigLoader();
        try {
            loader.load("/nonexistent/path/micro-mcp.yml");
            fail("Should throw McpException");
        } catch (Exception e) {
            // expected
        }
    }

    // --- 系统属性覆盖 ---

    @Test
    public void testSystemPropertyOverridesPort() throws Exception {
        System.setProperty("micro-mcp.transport.port", "7777");
        McpConfigLoader loader = new McpConfigLoader();
        String path = getClass().getClassLoader().getResource("micro-mcp.yml").getPath();
        McpServerConfig base = loader.load(path);
        McpServerConfig config = loader.loadWithOverrides(base, System.getProperties());
        assertEquals(7777, config.getTransport().getPort());
    }

    @Test
    public void testSystemPropertyOverridesTransportType() throws Exception {
        System.setProperty("micro-mcp.transport.type", "stdio");
        McpConfigLoader loader = new McpConfigLoader();
        String path = getClass().getClassLoader().getResource("micro-mcp.yml").getPath();
        McpServerConfig base = loader.load(path);
        McpServerConfig config = loader.loadWithOverrides(base, System.getProperties());
        assertEquals("stdio", config.getTransport().getType());
    }
}
