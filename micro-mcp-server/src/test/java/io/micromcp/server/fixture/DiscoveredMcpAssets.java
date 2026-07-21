package io.micromcp.server.fixture;

import io.micromcp.core.annotation.McpParam;
import io.micromcp.core.annotation.McpPrompt;
import io.micromcp.core.annotation.McpResource;
import io.micromcp.core.annotation.McpResourceSource;

@McpResourceSource
public class DiscoveredMcpAssets {

    @McpResource(
            uri = "config://server",
            name = "Server Config",
            description = "Server configuration",
            mimeType = "application/json")
    public String serverConfig() {
        return "{\"server\":\"test\"}";
    }

    @McpPrompt(name = "welcome", description = "Welcome prompt")
    public String welcome(@McpParam(name = "name", required = true) String name) {
        return "Welcome, " + name;
    }
}
