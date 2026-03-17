package io.micromcp.server;

import io.micromcp.core.*;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class DefaultMcpRegistryTest {

    private DefaultMcpRegistry registry;

    @Before
    public void setUp() {
        registry = new DefaultMcpRegistry();
    }

    // --- Tool ---

    @Test
    public void testRegisterAndGetTool() {
        ToolDefinition tool = tool("my_tool");
        registry.registerTool(tool);
        assertSame(tool, registry.getTool("my_tool"));
    }

    @Test
    public void testRegisterToolOverwritesDuplicate() {
        registry.registerTool(tool("dup"));
        ToolDefinition second = tool("dup");
        registry.registerTool(second);
        assertSame(second, registry.getTool("dup"));
    }

    @Test
    public void testUnregisterTool() {
        registry.registerTool(tool("gone"));
        registry.unregisterTool("gone");
        assertNull(registry.getTool("gone"));
    }

    @Test
    public void testUnregisterNonExistentToolSilent() {
        // should not throw
        registry.unregisterTool("does_not_exist");
    }

    @Test
    public void testListTools() {
        registry.registerTool(tool("a"));
        registry.registerTool(tool("b"));
        List<ToolDefinition> tools = registry.listTools();
        assertEquals(2, tools.size());
    }

    @Test
    public void testListToolsEmpty() {
        assertTrue(registry.listTools().isEmpty());
    }

    @Test
    public void testGetNonExistentToolReturnsNull() {
        assertNull(registry.getTool("missing"));
    }

    // --- Resource ---

    @Test
    public void testRegisterAndGetResource() {
        ResourceDefinition res = resource("file://test.txt");
        registry.registerResource(res);
        assertSame(res, registry.getResource("file://test.txt"));
    }

    @Test
    public void testListResources() {
        registry.registerResource(resource("file://a.txt"));
        registry.registerResource(resource("file://b.txt"));
        assertEquals(2, registry.listResources().size());
    }

    @Test
    public void testGetNonExistentResourceReturnsNull() {
        assertNull(registry.getResource("file://missing.txt"));
    }

    // --- Prompt ---

    @Test
    public void testRegisterAndGetPrompt() {
        PromptDefinition prompt = prompt("greet");
        registry.registerPrompt(prompt);
        assertSame(prompt, registry.getPrompt("greet"));
    }

    @Test
    public void testListPrompts() {
        registry.registerPrompt(prompt("p1"));
        registry.registerPrompt(prompt("p2"));
        assertEquals(2, registry.listPrompts().size());
    }

    @Test
    public void testGetNonExistentPromptReturnsNull() {
        assertNull(registry.getPrompt("missing"));
    }

    // --- helpers ---

    private ToolDefinition tool(String name) {
        ToolDefinition t = new ToolDefinition();
        t.setName(name);
        return t;
    }

    private ResourceDefinition resource(String uri) {
        ResourceDefinition r = new ResourceDefinition();
        r.setUri(uri);
        return r;
    }

    private PromptDefinition prompt(String name) {
        PromptDefinition p = new PromptDefinition();
        p.setName(name);
        return p;
    }
}
