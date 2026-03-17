package io.micromcp.config;

import io.micromcp.core.McpException;
import org.yaml.snakeyaml.Yaml;
import java.io.InputStream;
import java.io.FileInputStream;
import java.util.Properties;

public class McpConfigLoader {

    public McpServerConfig load(String configPath) throws McpException {
        try (InputStream input = new FileInputStream(configPath)) {
            Yaml yaml = new Yaml();
            return yaml.loadAs(input, McpServerConfig.class);
        } catch (Exception e) {
            throw new McpException("Failed to load config from " + configPath, e);
        }
    }

    public McpServerConfig loadFromClasspath() {
        String[] candidates = {"micro-mcp.yml", "micro-mcp.yaml", "micro-mcp.properties"};
        for (String name : candidates) {
            InputStream input = getClass().getClassLoader().getResourceAsStream(name);
            if (input != null) {
                try {
                    Yaml yaml = new Yaml();
                    return yaml.loadAs(input, McpServerConfig.class);
                } catch (Exception e) {
                    // Try next
                } finally {
                    try { input.close(); } catch (Exception ignored) {}
                }
            }
        }
        return createDefault();
    }

    public McpServerConfig loadWithOverrides(McpServerConfig base, Properties systemProperties) {
        if (base.getTransport() == null) {
            base.setTransport(new TransportConfig());
        }
        String port = systemProperties.getProperty("micro-mcp.transport.port");
        if (port != null) base.getTransport().setPort(Integer.parseInt(port));

        String type = systemProperties.getProperty("micro-mcp.transport.type");
        if (type != null) base.getTransport().setType(type);

        String host = systemProperties.getProperty("micro-mcp.transport.host");
        if (host != null) base.getTransport().setHost(host);

        String basePath = systemProperties.getProperty("micro-mcp.transport.basePath");
        if (basePath != null) base.getTransport().setBasePath(basePath);

        if (base.getSecurity() == null) {
            base.setSecurity(new SecurityConfig());
        }
        String secEnabled = systemProperties.getProperty("micro-mcp.security.enabled");
        if (secEnabled != null) base.getSecurity().setEnabled(Boolean.parseBoolean(secEnabled));

        return base;
    }

    private McpServerConfig createDefault() {
        McpServerConfig config = new McpServerConfig();
        config.setTransport(new TransportConfig());
        config.setScanner(new ScannerConfig());
        config.setSecurity(new SecurityConfig());
        return config;
    }
}
