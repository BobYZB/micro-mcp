package io.micromcp.server.fixture;

import io.micromcp.core.annotation.McpParam;
import io.micromcp.core.annotation.McpTool;
import io.micromcp.core.annotation.McpToolSource;

@McpToolSource
public class DiscoveredUserService {

    @McpTool(name = "users_get", description = "Get a user by id")
    public String getUser(@McpParam(name = "id") String id) {
        return id;
    }
}
