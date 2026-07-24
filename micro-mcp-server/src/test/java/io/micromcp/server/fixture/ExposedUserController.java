package io.micromcp.server.fixture;

import io.micromcp.core.annotation.McpExpose;

@McpExpose
@Path("/api/users")
public class ExposedUserController {

    @GET
    @Path("/{id}")
    public Object getUser(@PathParam("id") String id) {
        return null;
    }

    @POST
    public Object createUser(@RequestBody Object body) {
        return null;
    }
}
