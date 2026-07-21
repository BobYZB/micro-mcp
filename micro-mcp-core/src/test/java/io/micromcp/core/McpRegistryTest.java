package io.micromcp.core;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * Tests for DefaultMcpRegistry — the central registry implementation.
 */
public class McpRegistryTest {

    private McpRegistry registry;

    @Before
    public void setUp() {
        registry = new DefaultMcpRegistry();
    }

    // --- Tool registration ---

    @Test
    public void testRegisterAndGetTool() {
        ToolDefinition tool = ToolDefinition.builder()
                .name("users_list")
                .description("List all users")
                .build();

        registry.registerTool(tool);

        ToolDefinition found = registry.getTool("users_list");
        assertNotNull(found);
        assertEquals("users_list", found.getName());
    }

    @Test
    public void testListToolsEmpty() {
        List<ToolDefinition> tools = registry.listTools();
        assertNotNull(tools);
        assertEquals(0, tools.size());
    }

    @Test
    public void testListToolsAfterRegistration() {
        registry.registerTool(ToolDefinition.builder().name("tool_a").description("A").build());
        registry.registerTool(ToolDefinition.builder().name("tool_b").description("B").build());

        List<ToolDefinition> tools = registry.listTools();
        assertEquals(2, tools.size());
    }

    @Test
    public void testGetNonExistentToolReturnsNull() {
        assertNull(registry.getTool("nonexistent"));
    }

    @Test
    public void testRegisterToolOverwritesExisting() {
        registry.registerTool(ToolDefinition.builder().name("tool").description("original").build());
        registry.registerTool(ToolDefinition.builder().name("tool").description("updated").build());

        assertEquals("updated", registry.getTool("tool").getDescription());
        assertEquals(1, registry.listTools().size());
    }

    @Test
    public void testUnregisterTool() {
        registry.registerTool(ToolDefinition.builder().name("tool").description("desc").build());
        registry.unregisterTool("tool");

        assertNull(registry.getTool("tool"));
        assertEquals(0, registry.listTools().size());
    }

    @Test
    public void testUnregisterNonExistentToolDoesNotThrow() {
        registry.unregisterTool("ghost"); // should not throw
    }

    // --- Resource registration ---

    @Test
    public void testRegisterAndGetResource() {
        ResourceDefinition res = ResourceDefinition.builder()
                .uri("file:///config.json")
                .name("config")
                .build();

        registry.registerResource(res);
        ResourceDefinition found = registry.getResource("file:///config.json");
        assertNotNull(found);
        assertEquals("config", found.getName());
    }

    @Test
    public void testListResourcesEmpty() {
        assertEquals(0, registry.listResources().size());
    }

    @Test
    public void testGetNonExistentResourceReturnsNull() {
        assertNull(registry.getResource("file:///missing"));
    }

    @Test
    public void testRegisterAndGetResourceTemplate() {
        ResourceTemplateDefinition template = ResourceTemplateDefinition.builder()
                .uriTemplate("file:///{path}")
                .name("File")
                .description("File template")
                .mimeType("text/plain")
                .build();

        registry.registerResourceTemplate(template);

        ResourceTemplateDefinition found = registry.getResourceTemplate("file:///{path}");
        assertNotNull(found);
        assertEquals("File", found.getName());
        assertEquals("text/plain", found.getMimeType());
        assertEquals(1, registry.listResourceTemplates().size());
    }

    // --- Prompt registration ---

    @Test
    public void testRegisterAndGetPrompt() {
        PromptDefinition prompt = PromptDefinition.builder()
                .name("greeting")
                .description("Generate greeting")
                .build();

        registry.registerPrompt(prompt);
        PromptDefinition found = registry.getPrompt("greeting");
        assertNotNull(found);
        assertEquals("greeting", found.getName());
    }

    @Test
    public void testListPromptsEmpty() {
        assertEquals(0, registry.listPrompts().size());
    }

    @Test
    public void testGetNonExistentPromptReturnsNull() {
        assertNull(registry.getPrompt("missing"));
    }

    // --- Edge cases ---

    @Test(expected = IllegalArgumentException.class)
    public void testRegisterNullToolThrows() {
        registry.registerTool(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testRegisterNullResourceThrows() {
        registry.registerResource(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testRegisterNullPromptThrows() {
        registry.registerPrompt(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testRegisterNullResourceTemplateThrows() {
        registry.registerResourceTemplate(null);
    }

    @Test
    public void testListToolsReturnsUnmodifiableCopy() {
        registry.registerTool(ToolDefinition.builder().name("t").description("d").build());
        List<ToolDefinition> list = registry.listTools();
        try {
            list.add(ToolDefinition.builder().name("extra").description("x").build());
        } catch (UnsupportedOperationException e) {
            // acceptable
        }
        // original registry should still have only 1 tool
        assertEquals(1, registry.listTools().size());
    }

    @Test
    public void testListChangedListenerReceivesRegistryChanges() {
        final List<String> changes = new java.util.ArrayList<String>();
        registry.addListChangedListener(changes::add);

        registry.registerTool(ToolDefinition.builder().name("t").description("d").build());
        registry.registerResource(ResourceDefinition.builder().uri("file:///a").name("A").build());
        registry.registerResourceTemplate(ResourceTemplateDefinition.builder()
                .uriTemplate("file:///{path}")
                .name("File")
                .build());
        registry.registerPrompt(PromptDefinition.builder().name("p").description("P").build());

        assertEquals("tools", changes.get(0));
        assertEquals("resources", changes.get(1));
        assertEquals("resources", changes.get(2));
        assertEquals("prompts", changes.get(3));
    }
}
