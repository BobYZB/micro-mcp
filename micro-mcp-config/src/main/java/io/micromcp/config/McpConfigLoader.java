package io.micromcp.config;

import io.micromcp.core.McpException;
import org.yaml.snakeyaml.Yaml;
import java.io.InputStream;
import java.io.FileInputStream;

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

    private McpServerConfig createDefault() {
        McpServerConfig config = new McpServerConfig();
        config.setTransport(new TransportConfig());
        config.setScanner(new ScannerConfig());
        config.setSecurity(new SecurityConfig());
        return config;
    }
}
