package io.micromcp.transport;

/**
 * Configuration for the transport layer.
 */
public class TransportConfig {

    private String type = "sse";
    private int port = 8080;
    private String basePath = "/mcp";
    private String host = "127.0.0.1";
    private SecurityConfig security = new SecurityConfig();

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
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

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public SecurityConfig getSecurity() {
        return security;
    }

    public void setSecurity(SecurityConfig security) {
        this.security = security != null ? security : new SecurityConfig();
    }
}
