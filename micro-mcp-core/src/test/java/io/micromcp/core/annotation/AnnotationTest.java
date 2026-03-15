package io.micromcp.core.annotation;

import org.junit.Test;
import static org.junit.Assert.*;

public class AnnotationTest {

    @McpToolSource(namespace = "user")
    static class TestToolSource {
        @McpTool(name = "list_users", description = "列出用户", tags = {"user"})
        public void listUsers(@McpParam(name = "page", required = true) int page) {
        }

        @McpIgnore
        public void ignoredMethod() {
        }
    }

    @McpExpose
    static class TestExpose {
    }

    @McpResourceSource
    static class TestResourceSource {
        @McpResource(uri = "file:///config", name = "config", mimeType = "application/json")
        public String readConfig() {
            return null;
        }
    }

    static class TestPromptSource {
        @McpPrompt(name = "code_review", description = "代码评审")
        public void codeReview() {
        }
    }

    @Test
    public void testMcpToolSourceAnnotation() {
        McpToolSource annotation = TestToolSource.class.getAnnotation(McpToolSource.class);
        assertNotNull(annotation);
        assertEquals("user", annotation.namespace());
    }

    @Test
    public void testMcpToolAnnotation() throws Exception {
        McpTool annotation = TestToolSource.class.getMethod("listUsers", int.class).getAnnotation(McpTool.class);
        assertNotNull(annotation);
        assertEquals("list_users", annotation.name());
        assertEquals("列出用户", annotation.description());
        assertEquals(1, annotation.tags().length);
        assertEquals("user", annotation.tags()[0]);
    }

    @Test
    public void testMcpParamAnnotation() throws Exception {
        McpParam annotation = TestToolSource.class.getMethod("listUsers", int.class)
                .getParameters()[0].getAnnotation(McpParam.class);
        assertNotNull(annotation);
        assertEquals("page", annotation.name());
        assertTrue(annotation.required());
    }

    @Test
    public void testMcpExposeAnnotation() {
        assertTrue(TestExpose.class.isAnnotationPresent(McpExpose.class));
    }

    @Test
    public void testMcpIgnoreAnnotation() throws Exception {
        assertTrue(TestToolSource.class.getMethod("ignoredMethod").isAnnotationPresent(McpIgnore.class));
    }

    @Test
    public void testMcpResourceAnnotation() throws Exception {
        McpResource annotation = TestResourceSource.class.getMethod("readConfig").getAnnotation(McpResource.class);
        assertNotNull(annotation);
        assertEquals("file:///config", annotation.uri());
        assertEquals("config", annotation.name());
        assertEquals("application/json", annotation.mimeType());
    }

    @Test
    public void testMcpPromptAnnotation() throws Exception {
        McpPrompt annotation = TestPromptSource.class.getMethod("codeReview").getAnnotation(McpPrompt.class);
        assertNotNull(annotation);
        assertEquals("code_review", annotation.name());
        assertEquals("代码评审", annotation.description());
    }
}
