package io.micromcp.adapter.rest;

import io.micromcp.core.annotation.McpExpose;
import io.micromcp.core.annotation.McpIgnore;
import io.micromcp.core.annotation.McpTool;
import io.micromcp.core.annotation.McpParam;
import io.micromcp.core.annotation.McpToolSource;
import io.micromcp.adapter.AdapterConfig;
import io.micromcp.core.ToolDefinition;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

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
}
