package io.micromcp.config;

import com.google.gson.Gson;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class McpConfigLoader {

    private static final Gson GSON = new Gson();

    private static final String SYS_PROP_PREFIX = "micro-mcp.";

    private McpConfigLoader() {
    }

    public static McpServerConfig load(String path) throws IOException {
        McpServerConfig config;
        if (path.endsWith(".json")) {
            config = fromJsonFile(path);
        } else if (path.endsWith(".yaml") || path.endsWith(".yml")) {
            config = fromYamlFile(path);
        } else {
            config = fromPropertiesFile(path);
        }
        applySystemProperties(config);
        return config;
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
        config.getServer().setProtocolVersion(properties.getProperty("server.protocolVersion", config.getServer().getProtocolVersion()));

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
        config.getSecurity().setRateLimitEnabled(booleanValue(properties, "security.rateLimit.enabled", config.getSecurity().isRateLimitEnabled()));
        config.getSecurity().setRateLimitMaxRequests(integer(properties, "security.rateLimit.maxRequests", config.getSecurity().getRateLimitMaxRequests()));
        config.getSecurity().setRateLimitWindowMs(longValue(properties, "security.rateLimit.windowMs", config.getSecurity().getRateLimitWindowMs()));
        config.getSecurity().setRateLimitKeyStrategy(properties.getProperty("security.rateLimit.keyStrategy", config.getSecurity().getRateLimitKeyStrategy()));

        applySystemProperties(config);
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
        if (config == null) {
            config = new McpServerConfig();
        }
        applySystemProperties(config);
        return config;
    }

    public static McpServerConfig fromYamlFile(String path) throws IOException {
        FileInputStream input = new FileInputStream(path);
        try {
            return fromYaml(input);
        } finally {
            input.close();
        }
    }

    public static McpServerConfig fromYaml(InputStream input) throws IOException {
        Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8);
        Object raw = new Yaml(new SafeConstructor()).load(reader);
        if (raw == null) {
            McpServerConfig config = new McpServerConfig();
            applySystemProperties(config);
            return config;
        }
        if (!(raw instanceof Map)) {
            throw new IOException("YAML config root must be a mapping");
        }
        Object normalized = normalizeYamlDates(raw);
        McpServerConfig config = GSON.fromJson(GSON.toJsonTree(normalized), McpServerConfig.class);
        if (config == null) {
            config = new McpServerConfig();
        }
        applySystemProperties(config);
        return config;
    }

    /**
     * Recursively converts {@link Date} objects produced by SnakeYAML back to
     * their ISO-8601 local-date string representation, so that Gson serializes
     * them verbatim instead of using its default date format.
     */
    @SuppressWarnings("unchecked")
    private static Object normalizeYamlDates(Object raw) {
        if (raw instanceof Date) {
            return DateTimeFormatter.ISO_LOCAL_DATE.format(
                    ((Date) raw).toInstant().atZone(ZoneId.systemDefault()));
        }
        if (raw instanceof Map) {
            Map<Object, Object> normalized = new LinkedHashMap<Object, Object>();
            for (Map.Entry<Object, Object> entry : ((Map<Object, Object>) raw).entrySet()) {
                normalized.put(entry.getKey(), normalizeYamlDates(entry.getValue()));
            }
            return normalized;
        }
        if (raw instanceof List) {
            List<Object> normalized = new ArrayList<Object>(((List<Object>) raw).size());
            for (Object element : (List<Object>) raw) {
                normalized.add(normalizeYamlDates(element));
            }
            return normalized;
        }
        return raw;
    }

    public static void applySystemProperties(McpServerConfig config) {
        for (String key : System.getProperties().stringPropertyNames()) {
            if (key.startsWith(SYS_PROP_PREFIX)) {
                String path = key.substring(SYS_PROP_PREFIX.length());
                applyProperty(config, path, System.getProperty(key));
            }
        }
    }

    private static void applyProperty(McpServerConfig config, String path, String value) {
        int dot = path.indexOf('.');
        if (dot <= 0 || dot == path.length() - 1) {
            return;
        }
        String category = path.substring(0, dot);
        String field = path.substring(dot + 1);
        Object nested = invokeGetter(config, getterName(category));
        if (nested == null) {
            return;
        }
        invokeSetter(nested, setterName(field), value);
    }

    private static String getterName(String name) {
        return "get" + capitalize(name);
    }

    private static String setterName(String name) {
        return "set" + capitalize(name);
    }

    private static String capitalize(String name) {
        if (name == null || name.isEmpty()) {
            return name;
        }
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private static Object invokeGetter(Object target, String name) {
        try {
            Method method = target.getClass().getMethod(name);
            return method.invoke(target);
        } catch (NoSuchMethodException e) {
            return null;
        } catch (InvocationTargetException e) {
            return null;
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    private static void invokeSetter(Object target, String name, String value) {
        for (Method method : target.getClass().getMethods()) {
            if (method.getName().equals(name)
                    && method.getParameterTypes().length == 1
                    && method.getReturnType() == void.class) {
                Object converted = convertValue(value, method.getParameterTypes()[0]);
                if (converted != null) {
                    try {
                        method.invoke(target, converted);
                    } catch (Exception e) {
                        // ignore malformed system property values
                    }
                }
                return;
            }
        }
    }

    private static Object convertValue(String value, Class<?> targetType) {
        if (targetType == String.class) {
            return value;
        }
        if (targetType == int.class || targetType == Integer.class) {
            try {
                return Integer.parseInt(value.trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        if (targetType == long.class || targetType == Long.class) {
            try {
                return Long.parseLong(value.trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        if (targetType == boolean.class || targetType == Boolean.class) {
            return Boolean.parseBoolean(value.trim());
        }
        if (List.class.isAssignableFrom(targetType)) {
            return csv(value);
        }
        return null;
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

    private static long longValue(Properties properties, String key, long defaultValue) {
        String value = properties.getProperty(key);
        return value == null || value.trim().isEmpty()
                ? defaultValue
                : Long.parseLong(value.trim());
    }

    private static List<String> csv(String value) {
        if (value == null || value.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return Arrays.asList(value.trim().split("\\s*,\\s*"));
    }
}
