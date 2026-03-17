package io.micromcp.protocol.handler;

import io.micromcp.core.*;
import io.micromcp.protocol.JsonRpcError;
import io.micromcp.protocol.JsonRpcException;
import io.micromcp.server.DefaultMcpRegistry;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class PromptsGetHandlerTest {

    private PromptDefinition prompt(String name) {
        PromptDefinition p = new PromptDefinition();
        p.setName(name);
        p.setDescription("test prompt");
        p.setRenderer(args -> {
            ContentItem content = new ContentItem();
            content.setType("text");
            content.setText("Hello " + args.getOrDefault("username", "World"));
            PromptMessage msg = new PromptMessage();
            msg.setRole("assistant");
            msg.setContent(content);
            PromptResult result = new PromptResult();
            result.setDescription("rendered");
            result.setMessages(Collections.singletonList(msg));
            return result;
        });
        return p;
    }

    @Test
    public void testGetExistingPrompt() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        reg.registerPrompt(prompt("greet"));

        PromptsGetHandler handler = new PromptsGetHandler(reg);
        Map<String, Object> params = new HashMap<>();
        params.put("name", "greet");
        Map<String, String> args = new HashMap<>();
        args.put("username", "Alice");
        params.put("arguments", args);

        Map result = (Map) handler.handle(params);
        assertEquals("rendered", result.get("description"));
        assertNotNull(result.get("messages"));
    }

    @Test
    public void testGetNonExistentPromptThrows() {
        PromptsGetHandler handler = new PromptsGetHandler(new DefaultMcpRegistry());
        Map<String, Object> params = new HashMap<>();
        params.put("name", "missing");
        try {
            handler.handle(params);
            fail("Should throw JsonRpcException");
        } catch (JsonRpcException e) {
            assertEquals(JsonRpcError.INVALID_PARAMS, e.getCode());
            assertTrue(e.getMessage().contains("missing"));
        }
    }

    @Test
    public void testNullArgumentsDefaultsToEmpty() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        reg.registerPrompt(prompt("greet"));

        PromptsGetHandler handler = new PromptsGetHandler(reg);
        Map<String, Object> params = new HashMap<>();
        params.put("name", "greet");

        Map result = (Map) handler.handle(params);
        assertNotNull(result);
    }

    @Test
    public void testArgumentsPassedToRenderer() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        final Map[] captured = new Map[1];
        PromptDefinition p = new PromptDefinition();
        p.setName("capture");
        p.setRenderer(args -> { captured[0] = args; return new PromptResult(); });
        reg.registerPrompt(p);

        PromptsGetHandler handler = new PromptsGetHandler(reg);
        Map<String, Object> params = new HashMap<>();
        params.put("name", "capture");
        Map<String, String> args = new HashMap<>();
        args.put("key", "val");
        params.put("arguments", args);

        handler.handle(params);
        assertEquals("val", captured[0].get("key"));
    }
}
