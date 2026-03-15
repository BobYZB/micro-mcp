package io.micromcp.adapter;

import io.micromcp.config.AdapterConfig;

public class DiscoveryContext {
    private AdapterConfig config;
    private ClassLoader classLoader;

    public AdapterConfig getConfig() {
        return config;
    }

    public void setConfig(AdapterConfig config) {
        this.config = config;
    }

    public ClassLoader getClassLoader() {
        return classLoader;
    }

    public void setClassLoader(ClassLoader classLoader) {
        this.classLoader = classLoader;
    }
}
