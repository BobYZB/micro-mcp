package io.micromcp.protocol.handler;

import io.micromcp.core.*;
import io.micromcp.server.DefaultMcpRegistry;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class ToolsListHandlerTest {

    private ToolDefinition tool(String name, String desc) {
        ToolDefinition t = new ToolDefinition();
        t.setName(name);
        t.setDescription(desc);
        JsonSchema schema = new JsonSchema();
        schema.setType("object");
        t.setInputSchema(schema);
        return t;
    }

    @Test
    public void testEmptyRegistry() throws Exception {
        ToolsListHandler handler = new ToolsListHandler(new DefaultMcpRegistry());
        Map result = (Map) handler.handle(new HashMap<>());
        List tools = (List) result.get("tools");
        assertNotNull(tools);
        assertTrue(tools.isEmpty());
    }

    @Test
    public void testListsRegisteredTools() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        reg.registerTool(tool("users_list", "列出用户"));
        reg.registerTool(tool("users_create", "创建用户"));

        ToolsListHandler handler = new ToolsListHandler(reg);
        Map result = (Map) handler.handle(new HashMap<>());
        List tools = (List) result.get("tools");
        assertEquals(2, tools.size());
    }

    @Test
    public void testToolEntryHasNameDescriptionSchema() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        reg.registerTool(tool("my_tool", "my desc"));

        ToolsListHandler handler = new ToolsListHandler(reg);
        Map result = (Map) handler.handle(new HashMap<>());
        List tools = (List) result.get("tools");
        Map entry = (Map) tools.get(0);

        assertEquals("my_tool", entry.get("name"));
        assertEquals("my desc", entry.get("description"));
        assertNotNull(entry.get("inputSchema"));
    }
}
