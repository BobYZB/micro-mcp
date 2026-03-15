package io.micromcp.config;

import java.util.ArrayList;
import java.util.List;

public class McpServerConfig {
    private ServerConfig server;
    private TransportConfig transport;
    private ScannerConfig scanner;
    private SecurityConfig security;
    private List<AdapterConfig> adapters = new ArrayList<>();

    public ServerConfig getServer() {
        return server;
    }

    public void setServer(ServerConfig server) {
        this.server = server;
    }

    public TransportConfig getTransport() {
        return transport;
    }

    public void setTransport(TransportConfig transport) {
        this.transport = transport;
    }

    public ScannerConfig getScanner() {
        return scanner;
    }

    public void setScanner(ScannerConfig scanner) {
        this.scanner = scanner;
    }

    public SecurityConfig getSecurity() {
        return security;
    }

    public void setSecurity(SecurityConfig security) {
        this.security = security;
    }

    public List<AdapterConfig> getAdapters() {
        return adapters;
    }

    public void setAdapters(List<AdapterConfig> adapters) {
        this.adapters = adapters;
    }
}
