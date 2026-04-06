package io.micromcp.transport;

/**
 * Configuration for the transport layer.
 */
public class TransportConfig {

    private String type = "sse";
    private int port = 8080;
    private String basePath = "/mcp";
    private String host = "0.0.0.0";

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
}
