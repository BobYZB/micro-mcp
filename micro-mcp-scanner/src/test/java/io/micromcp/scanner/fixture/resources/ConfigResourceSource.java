package io.micromcp.scanner.fixture.resources;

import io.micromcp.core.annotation.McpResource;
import io.micromcp.core.annotation.McpResourceSource;

@McpResourceSource
public class ConfigResourceSource {

    @McpResource(uri = "file:///config.json", name = "config")
    public void getConfig() {}
}
