package io.micromcp.core;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;

public class PromptResultTest {

    @Test
    public void testDescriptionAndMessages() {
        ContentItem content = new ContentItem();
        content.setType("text");
        content.setText("Hello, Alice!");

        PromptMessage msg = new PromptMessage();
        msg.setRole("assistant");
        msg.setContent(content);

        PromptResult result = new PromptResult();
        result.setDescription("问候提示");
        result.setMessages(Collections.singletonList(msg));

        assertEquals("问候提示", result.getDescription());
        assertEquals(1, result.getMessages().size());
        assertEquals("assistant", result.getMessages().get(0).getRole());
    }

    @Test
    public void testMessagesImmutable() {
        PromptResult result = new PromptResult();
        result.setMessages(Collections.singletonList(new PromptMessage()));
        try {
            result.getMessages().add(new PromptMessage());
            fail("Should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException e) {
            // expected
        }
    }

    @Test
    public void testMessagesEmptyWhenNull() {
        PromptResult result = new PromptResult();
        assertNotNull(result.getMessages());
        assertTrue(result.getMessages().isEmpty());
    }

    @Test
    public void testUserAndAssistantRoles() {
        PromptMessage userMsg = new PromptMessage();
        userMsg.setRole("user");
        ContentItem userContent = new ContentItem();
        userContent.setType("text");
        userContent.setText("你好");
        userMsg.setContent(userContent);

        PromptMessage assistantMsg = new PromptMessage();
        assistantMsg.setRole("assistant");
        ContentItem assistantContent = new ContentItem();
        assistantContent.setType("text");
        assistantContent.setText("你好！有什么可以帮你？");
        assistantMsg.setContent(assistantContent);

        PromptResult result = new PromptResult();
        result.setMessages(Arrays.asList(userMsg, assistantMsg));

        assertEquals("user", result.getMessages().get(0).getRole());
        assertEquals("assistant", result.getMessages().get(1).getRole());
    }
}
