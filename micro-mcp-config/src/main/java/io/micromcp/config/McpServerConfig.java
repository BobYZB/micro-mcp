package io.micromcp.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class McpServerConfig {

    private Server server = new Server();
    private Transport transport = new Transport();
    private RestAdapter rest = new RestAdapter();
    private Security security = new Security();

    public Server getServer() {
        return server;
    }

    public void setServer(Server server) {
        this.server = server != null ? server : new Server();
    }

    public Transport getTransport() {
        return transport;
    }

    public void setTransport(Transport transport) {
        this.transport = transport != null ? transport : new Transport();
    }

    public RestAdapter getRest() {
        return rest;
    }

    public void setRest(RestAdapter rest) {
        this.rest = rest != null ? rest : new RestAdapter();
    }

    public Security getSecurity() {
        return security;
    }

    public void setSecurity(Security security) {
        this.security = security != null ? security : new Security();
    }

    public static class Server {
        private String name = "micro-mcp";
        private String version = "1.0.0";
        private String protocolVersion = "2026-07-28";

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getVersion() {
            return version;
        }

        public void setVersion(String version) {
            this.version = version;
        }

        public String getProtocolVersion() {
            return protocolVersion;
        }

        public void setProtocolVersion(String protocolVersion) {
            this.protocolVersion = protocolVersion;
        }
    }

    public static class Transport {
        private String type = "sse";
        private String host = "127.0.0.1";
        private int port = 8080;
        private String basePath = "/mcp";

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public String getHost() {
            return host;
        }

        public void setHost(String host) {
            this.host = host;
        }

        public int getPort() {
            return port;
        }

        public void setPort(int port) {
            this.port = port;
        }

        public String getBasePath() {
            return basePath;
        }

        public void setBasePath(String basePath) {
            this.basePath = basePath;
        }
    }

    public static class RestAdapter {
        private String baseUrl = "";
        private List<String> scanPackages = new ArrayList<String>();
        private String openApiFile = "";
        private Map<String, String> defaultHeaders = new HashMap<String, String>();
        private int connectTimeout = 5000;
        private int readTimeout = 30000;

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public List<String> getScanPackages() {
            return scanPackages;
        }

        public void setScanPackages(List<String> scanPackages) {
            this.scanPackages = scanPackages != null ? scanPackages : new ArrayList<String>();
        }

        public String getOpenApiFile() {
            return openApiFile;
        }

        public void setOpenApiFile(String openApiFile) {
            this.openApiFile = openApiFile;
        }

        public Map<String, String> getDefaultHeaders() {
            return defaultHeaders;
        }

        public void setDefaultHeaders(Map<String, String> defaultHeaders) {
            this.defaultHeaders = defaultHeaders != null ? defaultHeaders : new HashMap<String, String>();
        }

        public int getConnectTimeout() {
            return connectTimeout;
        }

        public void setConnectTimeout(int connectTimeout) {
            this.connectTimeout = connectTimeout;
        }

        public int getReadTimeout() {
            return readTimeout;
        }

        public void setReadTimeout(int readTimeout) {
            this.readTimeout = readTimeout;
        }
    }

    public static class Security {
        private boolean enabled = false;
        private String bearerToken = "";
        private List<String> allowedOrigins = new ArrayList<String>();

        private Map<String, String> apiKeys = new HashMap<String, String>();
        private Map<String, List<String>> userRoles = new HashMap<String, List<String>>();
        private Map<String, List<String>> rolePermissions = new HashMap<String, List<String>>();
        private Map<String, List<String>> acl = new HashMap<String, List<String>>();

        private boolean rateLimitEnabled = false;
        private int rateLimitMaxRequests = 100;
        private long rateLimitWindowMs = 60000;
        private String rateLimitKeyStrategy = "BY_SESSION";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getBearerToken() {
            return bearerToken;
        }

        public void setBearerToken(String bearerToken) {
            this.bearerToken = bearerToken;
        }

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins != null ? allowedOrigins : new ArrayList<String>();
        }

        public Map<String, String> getApiKeys() {
            return apiKeys;
        }

        public void setApiKeys(Map<String, String> apiKeys) {
            this.apiKeys = apiKeys != null ? apiKeys : new HashMap<String, String>();
        }

        public Map<String, List<String>> getUserRoles() {
            return userRoles;
        }

        public void setUserRoles(Map<String, List<String>> userRoles) {
            this.userRoles = userRoles != null ? userRoles : new HashMap<String, List<String>>();
        }

        public Map<String, List<String>> getRolePermissions() {
            return rolePermissions;
        }

        public void setRolePermissions(Map<String, List<String>> rolePermissions) {
            this.rolePermissions = rolePermissions != null ? rolePermissions : new HashMap<String, List<String>>();
        }

        public Map<String, List<String>> getAcl() {
            return acl;
        }

        public void setAcl(Map<String, List<String>> acl) {
            this.acl = acl != null ? acl : new HashMap<String, List<String>>();
        }

        public boolean isRateLimitEnabled() {
            return rateLimitEnabled;
        }

        public void setRateLimitEnabled(boolean rateLimitEnabled) {
            this.rateLimitEnabled = rateLimitEnabled;
        }

        public int getRateLimitMaxRequests() {
            return rateLimitMaxRequests;
        }

        public void setRateLimitMaxRequests(int rateLimitMaxRequests) {
            this.rateLimitMaxRequests = rateLimitMaxRequests;
        }

        public long getRateLimitWindowMs() {
            return rateLimitWindowMs;
        }

        public void setRateLimitWindowMs(long rateLimitWindowMs) {
            this.rateLimitWindowMs = rateLimitWindowMs;
        }

        public String getRateLimitKeyStrategy() {
            return rateLimitKeyStrategy;
        }

        public void setRateLimitKeyStrategy(String rateLimitKeyStrategy) {
            this.rateLimitKeyStrategy = rateLimitKeyStrategy != null ? rateLimitKeyStrategy : "BY_SESSION";
        }
    }
}
