package io.micromcp.protocol.handler;

import io.micromcp.core.*;
import io.micromcp.protocol.JsonRpcError;
import io.micromcp.protocol.JsonRpcException;
import io.micromcp.server.DefaultMcpRegistry;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class ToolsCallHandlerTest {

    private ToolResult textResult(String text, boolean isError) {
        ContentItem item = new ContentItem();
        item.setType("text");
        item.setText(text);
        ToolResult result = new ToolResult();
        result.setContent(Collections.singletonList(item));
        result.setError(isError);
        return result;
    }

    private ToolDefinition tool(String name, ToolInvoker invoker) {
        ToolDefinition t = new ToolDefinition();
        t.setName(name);
        t.setInvoker(invoker);
        return t;
    }

    @Test
    public void testCallExistingTool() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        reg.registerTool(tool("my_tool", args -> textResult("ok", false)));

        ToolsCallHandler handler = new ToolsCallHandler(reg);
        Map<String, Object> params = new HashMap<>();
        params.put("name", "my_tool");
        params.put("arguments", new HashMap<>());

        Map result = (Map) handler.handle(params);
        assertFalse((Boolean) result.get("isError"));
    }

    @Test
    public void testCallNonExistentToolThrows() {
        ToolsCallHandler handler = new ToolsCallHandler(new DefaultMcpRegistry());
        Map<String, Object> params = new HashMap<>();
        params.put("name", "missing_tool");
        try {
            handler.handle(params);
            fail("Should throw JsonRpcException");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_PARAMS, e.getCode());
            assertTrue(e.getMessage().contains("missing_tool"));
        }
    }

    @Test
    public void testCallToolReturnsErrorResult() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        reg.registerTool(tool("fail_tool", args -> textResult("error msg", true)));

        ToolsCallHandler handler = new ToolsCallHandler(reg);
        Map<String, Object> params = new HashMap<>();
        params.put("name", "fail_tool");

        Map result = (Map) handler.handle(params);
        assertTrue((Boolean) result.get("isError"));
    }

    @Test
    public void testCallToolWithToolInvocationException() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        reg.registerTool(tool("boom", args -> { throw new ToolInvocationException("invoke failed"); }));

        ToolsCallHandler handler = new ToolsCallHandler(reg);
        Map<String, Object> params = new HashMap<>();
        params.put("name", "boom");

        Map result = (Map) handler.handle(params);
        assertTrue((Boolean) result.get("isError"));
        List content = (List) result.get("content");
        io.micromcp.core.ContentItem item = (io.micromcp.core.ContentItem) content.get(0); assertTrue(item.getText().contains("invoke failed"));
    }

    @Test
    public void testNullArgumentsDefaultsToEmpty() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        final Map[] captured = new Map[1];
        reg.registerTool(tool("capture", args -> { captured[0] = args; return textResult("ok", false); }));

        ToolsCallHandler handler = new ToolsCallHandler(reg);
        Map<String, Object> params = new HashMap<>();
        params.put("name", "capture");

        handler.handle(params);
        assertNotNull(captured[0]);
        assertTrue(captured[0].isEmpty());
    }

    @Test
    public void testArgumentsPassedToInvoker() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        final Map[] captured = new Map[1];
        reg.registerTool(tool("echo", args -> { captured[0] = args; return textResult("ok", false); }));

        ToolsCallHandler handler = new ToolsCallHandler(reg);
        Map<String, Object> args = new HashMap<>();
        args.put("id", "123");
        Map<String, Object> params = new HashMap<>();
        params.put("name", "echo");
        params.put("arguments", args);

        handler.handle(params);
        assertEquals("123", captured[0].get("id"));
    }
}
