package io.micromcp.adapter.rest;

import io.micromcp.core.annotation.McpExpose;
import io.micromcp.core.annotation.McpIgnore;
import io.micromcp.core.annotation.McpTool;
import io.micromcp.core.annotation.McpParam;
import io.micromcp.core.annotation.McpToolSource;
import io.micromcp.adapter.AdapterConfig;
import io.micromcp.core.JsonSchema;
import io.micromcp.core.PromptDefinition;
import io.micromcp.core.PromptResult;
import io.micromcp.core.ResourceContent;
import io.micromcp.core.ResourceDefinition;
import io.micromcp.core.ToolDefinition;
import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for AnnotationDiscoveryStrategy — scans @McpExpose/@McpTool annotations
 * to discover REST endpoints and produce ToolDefinition instances.
 */
public class AnnotationDiscoveryStrategyTest {

    // --- Fixture classes ---

    @McpExpose
    static class UserController {

        @McpTool(name = "users_list", description = "List all users")
        public Object listUsers() {
            return null;
        }

        @McpTool(name = "users_getById", description = "Get user by ID")
        public Object getUserById(
                @McpParam(name = "id", description = "User ID", required = true) String id) {
            return null;
        }

        @McpIgnore
        public Object deleteUser(String id) {
            return null;
        }
    }

    @McpToolSource
    static class OrderService {

        @McpTool(name = "orders_create", description = "Create an order")
        public Object createOrder(
                @McpParam(name = "item", description = "Item name", required = true) String item,
                @McpParam(name = "quantity", description = "Quantity", required = false) int quantity) {
            return null;
        }
    }

    static class PlainClass {
        public Object doSomething() {
            return null;
        }
    }

    @McpExpose
    @Path("/api/users")
    static class JaxRsStyleController {

        @GET
        @Path("/{id}")
        @McpTool(name = "users_get", description = "Get user")
        public Object getUser(
                @PathParam("id") @McpParam(name = "id") String id,
                @QueryParam("verbose") @McpParam(name = "verbose", required = false) boolean verbose,
                @HeaderParam("X-Trace-Id") @McpParam(name = "traceId", required = false) String traceId,
                @CookieParam("sid") @McpParam(name = "sessionId", required = false) String sessionId) {
            return null;
        }

        @POST
        @Path("/")
        @McpTool(name = "users_create", description = "Create user")
        public Object createUser(@RequestBody Object body) {
            return null;
        }
    }

    @McpExpose
    @RequestMapping(path = "/api/orders")
    static class SpringStyleController {

        @RequestMapping(path = "/{id}", method = RequestMethod.PUT)
        @McpTool(name = "orders_update", description = "Update order")
        public Object updateOrder(
                @PathVariable("id") @McpParam(name = "id") String id,
                @RequestParam(value = "status", required = false, defaultValue = "new")
                @McpParam(name = "status", required = false) String status) {
            return null;
        }
    }

    @McpToolSource(namespace = "billing")
    static class NamespacedToolSource {

        @McpTool(name = "invoices_list", description = "List invoices")
        public Object listInvoices() {
            return null;
        }
    }

    @McpToolSource
    static class DuplicateToolSource {

        @McpTool(name = "duplicate_tool", description = "First")
        public Object first() {
            return null;
        }

        @McpTool(name = "duplicate_tool", description = "Second")
        public Object second() {
            return null;
        }
    }

    @io.micromcp.core.annotation.McpResourceSource
    static class ConfigResources {

        @io.micromcp.core.annotation.McpResource(
                uri = "config://app",
                name = "App Config",
                description = "Application config",
                mimeType = "application/json")
        public String appConfig() {
            return "{\"enabled\":true}";
        }
    }

    static class GreetingPrompts {

        @io.micromcp.core.annotation.McpPrompt(name = "greet", description = "Greeting prompt")
        public String greet(@McpParam(name = "name", description = "Name", required = true) String name) {
            return "Hello, " + name;
        }
    }

    @McpExpose
    @Path("/api/users")
    static class ZeroCodeJaxRsController {

        @GET
        public Object listUsers() {
            return null;
        }

        @GET
        @Path("/{id}")
        public Object getUser(@PathParam("id") String id) {
            return null;
        }

        @POST
        public Object createUser(@RequestBody Object body) {
            return null;
        }

        @PUT
        @Path("/{id}")
        public Object updateUser(@PathParam("id") String id, @QueryParam("reason") String reason) {
            return null;
        }

        @DELETE
        @Path("/{id}")
        @McpIgnore
        public Object deleteUser(@PathParam("id") String id) {
            return null;
        }

        public Object helper() {
            return null;
        }

        @GET
        private Object privateList() {
            return null;
        }

        @GET
        public static Object staticList() {
            return null;
        }
    }

    @McpExpose
    @RequestMapping(path = "/api/orders")
    static class ZeroCodeSpringController {

        @RequestMapping(method = RequestMethod.GET)
        public Object listOrders() {
            return null;
        }

        @RequestMapping(path = "/{id}", method = RequestMethod.GET)
        public Object getOrder(@PathVariable("id") String id, @RequestParam(value = "expand", required = false) String expand) {
            return null;
        }
    }

    @McpExpose
    @McpToolSource(namespace = "billing")
    @Path("/api/invoices")
    static class ZeroCodeNamespacedController {

        @GET
        public Object listInvoices() {
            return null;
        }
    }

    @McpExpose
    @Path("/api/items")
    static class ZeroCodeMixedController {

        @GET
        @McpTool(name = "custom_get", description = "Custom get")
        public Object customGet() {
            return null;
        }

        @GET
        @Path("/{id}")
        public Object getItem(@PathParam("id") String id) {
            return null;
        }
    }

    @McpExpose
    @Path("/api/conflicts")
    static class ZeroCodeDuplicateController {

        @GET
        @Path("/{id}")
        public Object first(@PathParam("id") String id) {
            return null;
        }

        @GET
        @Path("/{id}")
        public Object second(@PathParam("id") String id) {
            return null;
        }
    }

    static class SimpleBody {
        public String name;
        public int age;
    }

    static class Address {
        public String city;
    }

    static class NestedBody {
        public String name;
        public Address address;
        public java.util.List<String> tags;
    }

    @McpExpose
    @Path("/api/bodies")
    static class BodyController {

        @POST
        public Object createSimple(@RequestBody SimpleBody body) {
            return null;
        }

        @POST
        @Path("/complex")
        public Object createComplex(@RequestBody NestedBody body) {
            return null;
        }

        @POST
        @Path("/list")
        public Object createList(@RequestBody java.util.List<SimpleBody> bodies) {
            return null;
        }
    }

    // --- Tests ---

    @Test
    public void testDiscoverToolsFromMcpExposeClass() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(UserController.class), config);

        assertFalse(tools.isEmpty());
    }

    @Test
    public void testMcpIgnoreExcludesMethod() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(UserController.class), config);

        // deleteUser is @McpIgnore — should not appear
        for (ToolDefinition tool : tools) {
            assertFalse("deleteUser should be excluded",
                    tool.getName().contains("delete"));
        }
    }

    @Test
    public void testDiscoveredToolHasCorrectName() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(UserController.class), config);

        boolean found = false;
        for (ToolDefinition tool : tools) {
            if ("users_list".equals(tool.getName())) {
                found = true;
                break;
            }
        }
        assertTrue("Expected tool 'users_list' to be discovered", found);
    }

    @Test
    public void testDiscoveredToolHasDescription() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(UserController.class), config);

        ToolDefinition listTool = null;
        for (ToolDefinition tool : tools) {
            if ("users_list".equals(tool.getName())) {
                listTool = tool;
                break;
            }
        }
        assertNotNull(listTool);
        assertEquals("List all users", listTool.getDescription());
    }

    @Test
    public void testDiscoveredToolHasInvoker() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(UserController.class), config);

        for (ToolDefinition tool : tools) {
            assertNotNull("Tool " + tool.getName() + " should have an invoker",
                    tool.getInvoker());
        }
    }

    @Test
    public void testDiscoverFromMcpToolSourceClass() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(OrderService.class), config);

        assertFalse(tools.isEmpty());
        assertEquals("orders_create", tools.get(0).getName());
    }

    @Test
    public void testDiscoveredToolHasCompleteInputSchema() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(OrderService.class), config);

        JsonSchema schema = findTool(tools, "orders_create").getInputSchema();
        assertNotNull(schema);
        assertEquals("object", schema.getType());
        assertEquals("string", schema.getProperties().get("item").getType());
        assertEquals("Item name", schema.getProperties().get("item").getDescription());
        assertEquals("integer", schema.getProperties().get("quantity").getType());
        assertTrue(schema.getRequired().contains("item"));
        assertFalse(schema.getRequired().contains("quantity"));
    }

    @Test
    public void testPlainClassProducesNoTools() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(PlainClass.class), config);

        assertTrue(tools.isEmpty());
    }

    @Test
    public void testEmptyClassListProducesNoTools() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>emptyList(), config);

        assertTrue(tools.isEmpty());
    }

    @Test
    public void testMultipleClassesDiscoveredTogether() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        List<Class<?>> classes = new java.util.ArrayList<Class<?>>();
        classes.add(UserController.class);
        classes.add(OrderService.class);

        List<ToolDefinition> tools = strategy.discover(classes, config);

        // UserController: 2 tools (@McpIgnore excludes 1), OrderService: 1 tool
        assertTrue("Expected at least 3 tools", tools.size() >= 3);
    }

    @Test
    public void testJaxRsStyleAnnotationsResolveEndpointDescriptor() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(JaxRsStyleController.class), config);

        RestEndpointDescriptor descriptor = descriptor(findTool(tools, "users_get"));
        assertEquals("GET", descriptor.getHttpMethod());
        assertEquals("/api/users/{id}", descriptor.getPath());
        assertEquals(ParameterLocation.PATH, parameter(descriptor, "id").getLocation());
        assertEquals(ParameterLocation.QUERY, parameter(descriptor, "verbose").getLocation());
        assertEquals(ParameterLocation.HEADER, parameter(descriptor, "traceId").getLocation());
        assertEquals(ParameterLocation.COOKIE, parameter(descriptor, "sessionId").getLocation());
    }

    @Test
    public void testRequestBodyAnnotationCreatesRequestBodyDescriptor() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(JaxRsStyleController.class), config);

        RestEndpointDescriptor descriptor = descriptor(findTool(tools, "users_create"));
        assertEquals("POST", descriptor.getHttpMethod());
        assertEquals("/api/users", descriptor.getPath());
        assertNotNull(descriptor.getRequestBody());
        assertTrue(descriptor.getRequestBody().isRequired());
    }

    @Test
    public void testSpringRequestMappingResolvesMethodPathAndDefaults() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(SpringStyleController.class), config);

        RestEndpointDescriptor descriptor = descriptor(findTool(tools, "orders_update"));
        assertEquals("PUT", descriptor.getHttpMethod());
        assertEquals("/api/orders/{id}", descriptor.getPath());
        assertEquals(ParameterLocation.PATH, parameter(descriptor, "id").getLocation());
        assertEquals(ParameterLocation.QUERY, parameter(descriptor, "status").getLocation());
        assertEquals("new", parameter(descriptor, "status").getDefaultValue());
    }

    @Test
    public void testSpringDefaultsAppearInInputSchema() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(SpringStyleController.class), config);

        JsonSchema statusSchema = findTool(tools, "orders_update")
                .getInputSchema()
                .getProperties()
                .get("status");
        assertEquals("new", statusSchema.getDefaultValue());
    }

    @Test
    public void testToolSourceNamespacePrefixesToolNames() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(NamespacedToolSource.class), config);

        assertNotNull(findTool(tools, "billing_invoices_list"));
    }

    @Test
    public void testDuplicateToolNamesAreSkippedAfterFirst() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(DuplicateToolSource.class), config);

        assertEquals(1, tools.size());
        assertEquals("duplicate_tool", tools.get(0).getName());
    }

    @Test
    public void testDiscoversAnnotatedResources() throws Exception {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();

        List<ResourceDefinition> resources = strategy.discoverResources(
                Collections.<Class<?>>singletonList(ConfigResources.class));

        assertEquals(1, resources.size());
        ResourceDefinition resource = resources.get(0);
        assertEquals("config://app", resource.getUri());
        assertEquals("App Config", resource.getName());
        assertEquals("application/json", resource.getMimeType());
        ResourceContent content = resource.getReader().read("config://app");
        assertEquals("{\"enabled\":true}", content.getText());
        assertEquals("application/json", content.getMimeType());
    }

    @Test
    public void testDiscoversAnnotatedPrompts() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();

        List<PromptDefinition> prompts = strategy.discoverPrompts(
                Collections.<Class<?>>singletonList(GreetingPrompts.class));

        assertEquals(1, prompts.size());
        PromptDefinition prompt = prompts.get(0);
        assertEquals("greet", prompt.getName());
        assertEquals(1, prompt.getArguments().size());
        assertEquals("name", prompt.getArguments().get(0).getName());
        Map<String, String> args = new HashMap<String, String>();
        args.put("name", "Bob");
        PromptResult result = prompt.getRenderer().render(args);
        assertEquals("Hello, Bob", result.getMessages().get(0).getContent().getText());
    }

    @Test
    public void testZeroCodeJaxRsExposesRestMethodsWithFr005Names() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();
        config.setBaseUrl("http://localhost:8080");

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(ZeroCodeJaxRsController.class), config);

        assertNotNull(findTool(tools, "users_list"));
        assertNotNull(findTool(tools, "users_getById"));
        assertNotNull(findTool(tools, "users_create"));
        assertNotNull(findTool(tools, "users_updateById"));
    }

    @Test
    public void testZeroCodeJaxRsDescriptorCorrect() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(ZeroCodeJaxRsController.class), config);

        RestEndpointDescriptor descriptor = descriptor(findTool(tools, "users_getById"));
        assertEquals("GET", descriptor.getHttpMethod());
        assertEquals("/api/users/{id}", descriptor.getPath());
    }

    @Test
    public void testZeroCodePathParamDiscoveredWithoutMcpParam() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(ZeroCodeJaxRsController.class), config);

        RestEndpointDescriptor descriptor = descriptor(findTool(tools, "users_getById"));
        RestParameter idParam = parameter(descriptor, "id");
        assertEquals(ParameterLocation.PATH, idParam.getLocation());
        assertTrue(idParam.isRequired());
    }

    @Test
    public void testZeroCodeQueryParamDiscoveredWithoutMcpParam() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(ZeroCodeJaxRsController.class), config);

        RestEndpointDescriptor descriptor = descriptor(findTool(tools, "users_updateById"));
        RestParameter reasonParam = parameter(descriptor, "reason");
        assertEquals(ParameterLocation.QUERY, reasonParam.getLocation());
        assertFalse(reasonParam.isRequired());
    }

    @Test
    public void testZeroCodeSpringRequestParamHonorsAttributes() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(ZeroCodeSpringController.class), config);

        RestEndpointDescriptor descriptor = descriptor(findTool(tools, "orders_getById"));
        RestParameter expandParam = parameter(descriptor, "expand");
        assertEquals(ParameterLocation.QUERY, expandParam.getLocation());
        assertFalse(expandParam.isRequired());
    }

    @Test
    public void testZeroCodeRequestBodyProducesBodySchema() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(ZeroCodeJaxRsController.class), config);

        RestEndpointDescriptor descriptor = descriptor(findTool(tools, "users_create"));
        assertNotNull(descriptor.getRequestBody());
    }

    @Test
    public void testZeroCodeDefaultDescription() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(ZeroCodeJaxRsController.class), config);

        ToolDefinition tool = findTool(tools, "users_getById");
        assertEquals("GET /api/users/{id}", tool.getDescription());
    }

    @Test
    public void testZeroCodeMcpIgnoreExcludesMethod() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(ZeroCodeJaxRsController.class), config);

        for (ToolDefinition tool : tools) {
            assertFalse("deleteUser should be excluded", tool.getName().contains("delete"));
        }
    }

    @Test
    public void testZeroCodeNonRestMethodNotExposed() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(ZeroCodeJaxRsController.class), config);

        for (ToolDefinition tool : tools) {
            assertFalse("helper should not be exposed", "helper".equals(tool.getName()));
        }
    }

    @Test
    public void testZeroCodePrivateAndStaticMethodsNotExposed() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(ZeroCodeJaxRsController.class), config);

        for (ToolDefinition tool : tools) {
            assertFalse(tool.getName().startsWith("private"));
            assertFalse(tool.getName().startsWith("static"));
        }
    }

    @Test
    public void testZeroCodeExplicitMcpToolWinsOverGeneration() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(ZeroCodeMixedController.class), config);

        ToolDefinition custom = findTool(tools, "custom_get");
        assertEquals("Custom get", custom.getDescription());
    }

    @Test
    public void testMcpToolSourceWithoutMcpExposeStillRequiresMcpTool() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(OrderService.class), config);

        assertEquals(1, tools.size());
        assertEquals("orders_create", tools.get(0).getName());
    }

    @Test
    public void testZeroCodeNamespacePrefixApplied() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(ZeroCodeNamespacedController.class), config);

        assertNotNull(findTool(tools, "billing_invoices_list"));
    }

    @Test
    public void testZeroCodeDuplicateGeneratedNamesSkippedAfterFirst() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(ZeroCodeDuplicateController.class), config);

        assertEquals(1, tools.size());
        assertEquals("conflicts_getById", tools.get(0).getName());
    }

    @Test
    public void testZeroCodeInputSchemaIncludesDiscoveredParamsInRequired() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(ZeroCodeJaxRsController.class), config);

        JsonSchema schema = findTool(tools, "users_getById").getInputSchema();
        assertTrue(schema.getRequired().contains("id"));
    }

    @Test
    public void testExplicitMcpToolWithRestParamOnlyNowIncluded() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(JaxRsStyleController.class), config);

        RestEndpointDescriptor descriptor = descriptor(findTool(tools, "users_get"));
        assertNotNull(parameter(descriptor, "id"));
        assertNotNull(parameter(descriptor, "verbose"));
    }

    @Test
    public void testZeroCodeSpringControllerExposesRestMethods() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(ZeroCodeSpringController.class), config);

        assertNotNull(findTool(tools, "orders_list"));
        assertNotNull(findTool(tools, "orders_getById"));
    }

    @Test
    public void testSimpleRequestBodyIsFlattenedIntoTopLevelParams() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(BodyController.class), config);

        JsonSchema schema = findTool(tools, "bodies_create").getInputSchema();
        assertEquals("string", schema.getProperties().get("name").getType());
        assertEquals("integer", schema.getProperties().get("age").getType());
        assertFalse(schema.getProperties().containsKey("body"));
    }

    @Test
    public void testNestedRequestBodyIsWrappedAsBodyParam() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(BodyController.class), config);

        JsonSchema schema = findTool(tools, "bodies_complex_create").getInputSchema();
        assertTrue(schema.getProperties().containsKey("body"));
        JsonSchema bodySchema = schema.getProperties().get("body");
        assertEquals("object", bodySchema.getType());
        assertTrue(bodySchema.getProperties().containsKey("address"));
        assertEquals("object", bodySchema.getProperties().get("address").getType());
    }

    @Test
    public void testArrayRequestBodyIsWrappedAsBodyParam() {
        AnnotationDiscoveryStrategy strategy = new AnnotationDiscoveryStrategy();
        AdapterConfig config = new AdapterConfig();

        List<ToolDefinition> tools = strategy.discover(
                Collections.<Class<?>>singletonList(BodyController.class), config);

        JsonSchema schema = findTool(tools, "bodies_list_create").getInputSchema();
        assertTrue(schema.getProperties().containsKey("body"));
        assertEquals("array", schema.getProperties().get("body").getType());
    }

    private ToolDefinition findTool(List<ToolDefinition> tools, String name) {
        for (ToolDefinition tool : tools) {
            if (name.equals(tool.getName())) {
                return tool;
            }
        }
        throw new AssertionError("Tool not found: " + name);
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

    @Target({ElementType.TYPE, ElementType.METHOD})
    @Retention(RetentionPolicy.RUNTIME)
    @interface Path {
        String value();
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @interface GET {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @interface POST {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @interface PUT {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @interface DELETE {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @interface PATCH {
    }

    @Target(ElementType.PARAMETER)
    @Retention(RetentionPolicy.RUNTIME)
    @interface PathParam {
        String value();
    }

    @Target(ElementType.PARAMETER)
    @Retention(RetentionPolicy.RUNTIME)
    @interface QueryParam {
        String value();
    }

    @Target(ElementType.PARAMETER)
    @Retention(RetentionPolicy.RUNTIME)
    @interface HeaderParam {
        String value();
    }

    @Target(ElementType.PARAMETER)
    @Retention(RetentionPolicy.RUNTIME)
    @interface CookieParam {
        String value();
    }

    @Target(ElementType.PARAMETER)
    @Retention(RetentionPolicy.RUNTIME)
    @interface RequestBody {
        boolean required() default true;
    }

    @Target({ElementType.TYPE, ElementType.METHOD})
    @Retention(RetentionPolicy.RUNTIME)
    @interface RequestMapping {
        String[] path() default {};

        String[] value() default {};

        RequestMethod[] method() default {};
    }

    enum RequestMethod {
        GET, POST, PUT, PATCH, DELETE
    }

    @Target(ElementType.PARAMETER)
    @Retention(RetentionPolicy.RUNTIME)
    @interface PathVariable {
        String value() default "";

        String name() default "";
    }

    @Target(ElementType.PARAMETER)
    @Retention(RetentionPolicy.RUNTIME)
    @interface RequestParam {
        String value() default "";

        String name() default "";

        boolean required() default true;

        String defaultValue() default "";
    }
}
