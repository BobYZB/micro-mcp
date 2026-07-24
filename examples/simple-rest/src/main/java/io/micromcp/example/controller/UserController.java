package io.micromcp.example.controller;

import io.micromcp.core.annotation.McpExpose;
import io.micromcp.example.api.GET;
import io.micromcp.example.api.POST;
import io.micromcp.example.api.Path;
import io.micromcp.example.api.PathParam;
import io.micromcp.example.api.RequestBody;
import io.micromcp.example.model.User;

import java.util.List;

/**
 * Zero-code REST controller exposed as MCP tools via {@code @McpExpose}.
 */
@McpExpose
@Path("/api/users")
public class UserController {

    @GET
    public List<User> listUsers() {
        return null;
    }

    @GET
    @Path("/{id}")
    public User getUser(@PathParam("id") String id) {
        return null;
    }

    @POST
    public User createUser(@RequestBody User user) {
        return null;
    }
}
