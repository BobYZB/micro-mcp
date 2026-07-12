package io.micromcp.config;

import com.google.gson.Gson;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

public final class McpConfigLoader {

    private static final Gson GSON = new Gson();

    private McpConfigLoader() {
    }

    public static McpServerConfig load(String path) throws IOException {
        if (path.endsWith(".json")) {
            return fromJsonFile(path);
        }
        return fromPropertiesFile(path);
    }

    public static McpServerConfig fromPropertiesFile(String path) throws IOException {
        FileInputStream input = new FileInputStream(path);
        try {
            return fromProperties(input);
        } finally {
            input.close();
        }
    }

    public static McpServerConfig fromProperties(InputStream input) throws IOException {
        Properties properties = new Properties();
        properties.load(input);
        return fromProperties(properties);
    }

    public static McpServerConfig fromProperties(Properties properties) {
        McpServerConfig config = new McpServerConfig();

        config.getServer().setName(properties.getProperty("server.name", config.getServer().getName()));
        config.getServer().setVersion(properties.getProperty("server.version", config.getServer().getVersion()));

        config.getTransport().setType(properties.getProperty("transport.type", config.getTransport().getType()));
        config.getTransport().setHost(properties.getProperty("transport.host", config.getTransport().getHost()));
        config.getTransport().setPort(integer(properties, "transport.port", config.getTransport().getPort()));
        config.getTransport().setBasePath(properties.getProperty("transport.basePath", config.getTransport().getBasePath()));

        config.getRest().setBaseUrl(properties.getProperty("rest.baseUrl", config.getRest().getBaseUrl()));
        config.getRest().setScanPackages(csv(properties.getProperty("rest.scanPackages", "")));
        config.getRest().setOpenApiFile(properties.getProperty("rest.openapi.file", config.getRest().getOpenApiFile()));
        config.getRest().setConnectTimeout(integer(properties, "rest.connectTimeout", config.getRest().getConnectTimeout()));
        config.getRest().setReadTimeout(integer(properties, "rest.readTimeout", config.getRest().getReadTimeout()));

        config.getSecurity().setEnabled(booleanValue(properties, "security.enabled", config.getSecurity().isEnabled()));
        config.getSecurity().setBearerToken(properties.getProperty("security.bearerToken", config.getSecurity().getBearerToken()));
        config.getSecurity().setAllowedOrigins(csv(properties.getProperty("security.allowedOrigins", "")));

        return config;
    }

    public static McpServerConfig fromJsonFile(String path) throws IOException {
        FileInputStream input = new FileInputStream(path);
        try {
            return fromJson(input);
        } finally {
            input.close();
        }
    }

    public static McpServerConfig fromJson(InputStream input) throws IOException {
        Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8);
        McpServerConfig config = GSON.fromJson(reader, McpServerConfig.class);
        return config != null ? config : new McpServerConfig();
    }

    private static int integer(Properties properties, String key, int defaultValue) {
        String value = properties.getProperty(key);
        return value == null || value.trim().isEmpty()
                ? defaultValue
                : Integer.parseInt(value.trim());
    }

    private static boolean booleanValue(Properties properties, String key, boolean defaultValue) {
        String value = properties.getProperty(key);
        return value == null || value.trim().isEmpty()
                ? defaultValue
                : Boolean.parseBoolean(value.trim());
    }

    private static List<String> csv(String value) {
        if (value == null || value.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return Arrays.asList(value.trim().split("\\s*,\\s*"));
    }
}
