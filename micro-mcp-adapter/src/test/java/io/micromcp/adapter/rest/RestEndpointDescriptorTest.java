package io.micromcp.adapter.rest;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for RestEndpointDescriptor, RestParameter, ParameterLocation, and RestRequestBody.
 */
public class RestEndpointDescriptorTest {

    // --- ParameterLocation enum ---

    @Test
    public void testParameterLocationValues() {
        assertEquals(4, ParameterLocation.values().length);
        assertEquals(ParameterLocation.PATH, ParameterLocation.valueOf("PATH"));
        assertEquals(ParameterLocation.QUERY, ParameterLocation.valueOf("QUERY"));
        assertEquals(ParameterLocation.HEADER, ParameterLocation.valueOf("HEADER"));
        assertEquals(ParameterLocation.COOKIE, ParameterLocation.valueOf("COOKIE"));
    }

    // --- RestParameter ---

    @Test
    public void testRestParameterBuilder() {
        RestParameter param = RestParameter.builder()
                .name("userId")
                .type("string")
                .location(ParameterLocation.PATH)
                .required(true)
                .description("The user ID")
                .build();

        assertEquals("userId", param.getName());
        assertEquals("string", param.getType());
        assertEquals(ParameterLocation.PATH, param.getLocation());
        assertTrue(param.isRequired());
        assertEquals("The user ID", param.getDescription());
        assertNull(param.getDefaultValue());
    }

    @Test
    public void testRestParameterWithDefaultValue() {
        RestParameter param = RestParameter.builder()
                .name("page")
                .type("integer")
                .location(ParameterLocation.QUERY)
                .required(false)
                .defaultValue("1")
                .build();

        assertFalse(param.isRequired());
        assertEquals("1", param.getDefaultValue());
    }

    @Test
    public void testRestParameterRequiredFalseByDefault() {
        RestParameter param = RestParameter.builder()
                .name("filter")
                .type("string")
                .location(ParameterLocation.QUERY)
                .build();

        assertFalse(param.isRequired());
    }

    // --- RestRequestBody ---

    @Test
    public void testRestRequestBodyDefaults() {
        RestRequestBody body = new RestRequestBody();

        assertEquals("application/json", body.getContentType());
        assertFalse(body.isRequired());
        assertFalse(body.isFlatten());
        assertNull(body.getSchema());
    }

    @Test
    public void testRestRequestBodySetters() {
        RestRequestBody body = new RestRequestBody();
        body.setRequired(true);
        body.setFlatten(true);
        body.setContentType("application/xml");

        assertTrue(body.isRequired());
        assertTrue(body.isFlatten());
        assertEquals("application/xml", body.getContentType());
    }

    // --- RestEndpointDescriptor ---

    @Test
    public void testRestEndpointDescriptorBuilder() {
        RestParameter param = RestParameter.builder()
                .name("id")
                .type("string")
                .location(ParameterLocation.PATH)
                .required(true)
                .build();

        RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                .httpMethod("GET")
                .path("/api/users/{id}")
                .description("Get user by ID")
                .parameters(Collections.singletonList(param))
                .build();

        assertEquals("GET", descriptor.getHttpMethod());
        assertEquals("/api/users/{id}", descriptor.getPath());
        assertEquals("Get user by ID", descriptor.getDescription());
        assertEquals(1, descriptor.getParameters().size());
        assertEquals("id", descriptor.getParameters().get(0).getName());
        assertNull(descriptor.getRequestBody());
    }

    @Test
    public void testRestEndpointDescriptorWithRequestBody() {
        RestRequestBody body = new RestRequestBody();
        body.setRequired(true);

        RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                .httpMethod("POST")
                .path("/api/users")
                .description("Create user")
                .requestBody(body)
                .build();

        assertEquals("POST", descriptor.getHttpMethod());
        assertTrue(descriptor.getRequestBody().isRequired());
    }

    @Test
    public void testRestEndpointDescriptorEmptyParametersByDefault() {
        RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                .httpMethod("GET")
                .path("/api/health")
                .build();

        assertTrue(descriptor.getParameters().isEmpty());
    }

    @Test
    public void testRestEndpointDescriptorMultipleParameters() {
        List<RestParameter> params = Arrays.asList(
                RestParameter.builder().name("p1").type("string").location(ParameterLocation.PATH).build(),
                RestParameter.builder().name("p2").type("integer").location(ParameterLocation.QUERY).build()
        );

        RestEndpointDescriptor descriptor = RestEndpointDescriptor.builder()
                .httpMethod("GET")
                .path("/api/items/{p1}")
                .parameters(params)
                .build();

        assertEquals(2, descriptor.getParameters().size());
    }
}
