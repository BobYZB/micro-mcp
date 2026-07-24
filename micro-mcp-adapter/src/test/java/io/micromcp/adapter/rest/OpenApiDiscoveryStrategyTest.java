package io.micromcp.adapter.rest;

import io.micromcp.adapter.AdapterConfig;
import io.micromcp.core.JsonSchema;
import io.micromcp.core.ToolDefinition;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class OpenApiDiscoveryStrategyTest {

    @Test
    public void testDiscoversOpenApi3Operation() {
        String spec = "{"
                + "\"openapi\":\"3.0.3\","
                + "\"paths\":{"
                + "\"/users/{id}\":{"
                + "\"get\":{"
                + "\"operationId\":\"getUser\","
                + "\"summary\":\"Get user\","
                + "\"parameters\":["
                + "{\"name\":\"id\",\"in\":\"path\",\"required\":true,\"schema\":{\"type\":\"string\"}},"
                + "{\"name\":\"verbose\",\"in\":\"query\",\"required\":false,\"schema\":{\"type\":\"boolean\"}}"
                + "]"
                + "}"
                + "}"
                + "}"
                + "}";

        List<ToolDefinition> tools = discover(spec);

        assertEquals(1, tools.size());
        assertEquals("getUser", tools.get(0).getName());
        RestEndpointDescriptor descriptor = descriptor(tools.get(0));
        assertEquals("GET", descriptor.getHttpMethod());
        assertEquals("/users/{id}", descriptor.getPath());
        assertEquals(ParameterLocation.PATH, parameter(descriptor, "id").getLocation());
        assertEquals(ParameterLocation.QUERY, parameter(descriptor, "verbose").getLocation());
    }

    @Test
    public void testDiscoversOpenApi3RequestBody() {
        String spec = "{"
                + "\"openapi\":\"3.0.3\","
                + "\"paths\":{"
                + "\"/users\":{"
                + "\"post\":{"
                + "\"operationId\":\"create-user\","
                + "\"description\":\"Create user\","
                + "\"requestBody\":{"
                + "\"required\":true,"
                + "\"content\":{\"application/json\":{\"schema\":{\"type\":\"object\"}}}"
                + "}"
                + "}"
                + "}"
                + "}"
                + "}";

        List<ToolDefinition> tools = discover(spec);

        assertEquals("create_user", tools.get(0).getName());
        RestEndpointDescriptor descriptor = descriptor(tools.get(0));
        assertEquals("POST", descriptor.getHttpMethod());
        assertNotNull(descriptor.getRequestBody());
        assertTrue(descriptor.getRequestBody().isRequired());
        assertEquals("application/json", descriptor.getRequestBody().getContentType());
    }

    @Test
    public void testGeneratesNameWhenOperationIdMissing() {
        String spec = "{"
                + "\"openapi\":\"3.0.3\","
                + "\"paths\":{\"/orders/{id}/items\":{\"delete\":{\"summary\":\"Delete item\"}}}"
                + "}";

        List<ToolDefinition> tools = discover(spec);

        assertEquals("orders_items_delete", tools.get(0).getName());
    }

    @Test
    public void testGeneratesFr005NameWhenOperationIdMissing() {
        String spec = "{"
                + "\"openapi\":\"3.0.3\","
                + "\"paths\":{\"\":null,\"/users\":{\"get\":{\"summary\":\"List users\"}}}"
                + "}";

        List<ToolDefinition> tools = discover(spec);

        assertEquals("users_list", tools.get(0).getName());
    }

    @Test
    public void testDiscoversSwagger2BodyParameter() {
        String spec = "{"
                + "\"swagger\":\"2.0\","
                + "\"paths\":{"
                + "\"/orders\":{"
                + "\"post\":{"
                + "\"operationId\":\"createOrder\","
                + "\"parameters\":["
                + "{\"name\":\"body\",\"in\":\"body\",\"required\":true,\"schema\":{\"type\":\"object\"}},"
                + "{\"name\":\"X-Request-Id\",\"in\":\"header\",\"required\":false,\"type\":\"string\"}"
                + "]"
                + "}"
                + "}"
                + "}"
                + "}";

        List<ToolDefinition> tools = discover(spec);

        RestEndpointDescriptor descriptor = descriptor(tools.get(0));
        assertNotNull(descriptor.getRequestBody());
        assertTrue(descriptor.getRequestBody().isRequired());
        assertEquals(ParameterLocation.HEADER, parameter(descriptor, "X-Request-Id").getLocation());
    }

    @Test
    public void testGeneratesCompleteInputSchemaFromOpenApi() {
        String spec = "{"
                + "\"openapi\":\"3.0.3\","
                + "\"components\":{\"schemas\":{\"CreateUser\":{"
                + "\"type\":\"object\","
                + "\"required\":[\"name\"],"
                + "\"properties\":{"
                + "\"name\":{\"type\":\"string\",\"description\":\"User name\"},"
                + "\"age\":{\"type\":\"integer\",\"default\":18},"
                + "\"roles\":{\"type\":\"array\",\"items\":{\"type\":\"string\"}}"
                + "}"
                + "}}},"
                + "\"paths\":{"
                + "\"/users/{id}\":{"
                + "\"post\":{"
                + "\"operationId\":\"updateUser\","
                + "\"parameters\":["
                + "{\"name\":\"id\",\"in\":\"path\",\"required\":true,\"schema\":{\"type\":\"string\"}},"
                + "{\"name\":\"mode\",\"in\":\"query\",\"schema\":{\"type\":\"string\",\"enum\":[\"fast\",\"safe\"]}}"
                + "],"
                + "\"requestBody\":{"
                + "\"required\":true,"
                + "\"content\":{\"application/json\":{\"schema\":{\"$ref\":\"#/components/schemas/CreateUser\"}}}"
                + "}"
                + "}"
                + "}"
                + "}"
                + "}";

        List<ToolDefinition> tools = discover(spec);

        JsonSchema schema = tools.get(0).getInputSchema();
        assertEquals("object", schema.getType());
        assertEquals("string", schema.getProperties().get("id").getType());
        assertEquals("string", schema.getProperties().get("mode").getType());
        assertTrue(schema.getProperties().get("mode").getEnumValues().contains("fast"));
        assertEquals("string", schema.getProperties().get("name").getType());
        assertEquals("User name", schema.getProperties().get("name").getDescription());
        assertEquals("integer", schema.getProperties().get("age").getType());
        assertEquals(18, ((Number) schema.getProperties().get("age").getDefaultValue()).intValue());
        assertEquals("array", schema.getProperties().get("roles").getType());
        assertEquals("string", schema.getProperties().get("roles").getItems().getType());
        assertTrue(schema.getRequired().contains("id"));
        assertTrue(schema.getRequired().contains("name"));
    }

    private List<ToolDefinition> discover(String spec) {
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");
        return new OpenApiDiscoveryStrategy().discover(spec, config);
    }

    private RestEndpointDescriptor descriptor(ToolDefinition tool) {
        return ((RestToolInvoker) tool.getInvoker()).getDescriptor();
    }

    private RestParameter parameter(RestEndpointDescriptor descriptor, String name) {
        for (RestParameter parameter : descriptor.getParameters()) {
            if (name.equals(parameter.getName())) {
                return parameter;
            }
        }
        throw new AssertionError("Parameter not found: " + name);
    }
}
