package io.micromcp.scanner.fixture.tools;

import io.micromcp.core.annotation.McpTool;
import io.micromcp.core.annotation.McpToolSource;

@McpToolSource(namespace = "users")
public class UserToolSource {

    @McpTool(name = "users_list", description = "List users")
    public void listUsers() {}

    @McpTool(name = "users_create", description = "Create user")
    public void createUser() {}
}
