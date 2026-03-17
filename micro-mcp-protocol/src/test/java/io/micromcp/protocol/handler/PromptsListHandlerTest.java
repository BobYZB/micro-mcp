package io.micromcp.protocol.handler;

import io.micromcp.core.*;
import io.micromcp.server.DefaultMcpRegistry;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class PromptsListHandlerTest {

    private PromptDefinition prompt(String name, String desc, boolean hasArgs) {
        PromptDefinition p = new PromptDefinition();
        p.setName(name);
        p.setDescription(desc);
        if (hasArgs) {
            PromptArgument arg = new PromptArgument();
            arg.setName("username");
            arg.setDescription("用户名");
            arg.setRequired(true);
            p.setArguments(Collections.singletonList(arg));
        }
        return p;
    }

    @Test
    public void testEmptyRegistry() throws Exception {
        PromptsListHandler handler = new PromptsListHandler(new DefaultMcpRegistry());
        Map result = (Map) handler.handle(new HashMap<>());
        List prompts = (List) result.get("prompts");
        assertNotNull(prompts);
        assertTrue(prompts.isEmpty());
    }

    @Test
    public void testListsRegisteredPrompts() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        reg.registerPrompt(prompt("greet", "问候", false));
        reg.registerPrompt(prompt("farewell", "告别", false));

        PromptsListHandler handler = new PromptsListHandler(reg);
        Map result = (Map) handler.handle(new HashMap<>());
        List prompts = (List) result.get("prompts");
        assertEquals(2, prompts.size());
    }

    @Test
    public void testPromptEntryFields() throws Exception {
        DefaultMcpRegistry reg = new DefaultMcpRegistry();
        reg.registerPrompt(prompt("greet", "问候语", true));

        PromptsListHandler handler = new PromptsListHandler(reg);
        Map result = (Map) handler.handle(new HashMap<>());
        List prompts = (List) result.get("prompts");
        Map entry = (Map) prompts.get(0);

        assertEquals("greet", entry.get("name"));
        assertEquals("问候语", entry.get("description"));
        List args = (List) entry.get("arguments");
        assertEquals(1, args.size());
        Map argEntry = (Map) args.get(0);
        assertEquals("username", argEntry.get("name"));
        assertTrue((Boolean) argEntry.get("required"));
    }
}
