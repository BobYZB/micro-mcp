package io.micromcp.core.annotation;

import org.junit.Test;

import java.lang.reflect.Method;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests verifying that all MCP annotations are correctly defined and readable at runtime.
 */
public class McpAnnotationsTest {

    // --- @McpToolSource ---

    @McpToolSource(namespace = "users")
    static class SampleToolSource {
        @McpTool(name = "users_list", description = "List all users", tags = {"users", "read"})
        public void listUsers(
                @McpParam(name = "page", description = "Page number", required = false) int page) {
        }

        @McpTool(name = "users_create", description = "Create a user")
        public void createUser() {
        }
    }

    @Test
    public void testMcpToolSourceAnnotationPresent() {
        McpToolSource ann = SampleToolSource.class.getAnnotation(McpToolSource.class);
        assertNotNull(ann);
        assertEquals("users", ann.namespace());
    }

    @Test
    public void testMcpToolSourceDefaultNamespace() throws Exception {
        @McpToolSource
        class NoNamespace {}
        McpToolSource ann = NoNamespace.class.getAnnotation(McpToolSource.class);
        assertEquals("", ann.namespace());
    }

    @Test
    public void testMcpToolAnnotationOnMethod() throws Exception {
        Method m = SampleToolSource.class.getMethod("listUsers", int.class);
        McpTool ann = m.getAnnotation(McpTool.class);
        assertNotNull(ann);
        assertEquals("users_list", ann.name());
        assertEquals("List all users", ann.description());
        assertEquals(2, ann.tags().length);
    }

    @Test
    public void testMcpToolDefaultTags() throws Exception {
        Method m = SampleToolSource.class.getMethod("createUser");
        McpTool ann = m.getAnnotation(McpTool.class);
        assertEquals(0, ann.tags().length);
    }

    @Test
    public void testMcpParamAnnotationOnParameter() throws Exception {
        Method m = SampleToolSource.class.getMethod("listUsers", int.class);
        java.lang.annotation.Annotation[][] paramAnns = m.getParameterAnnotations();
        McpParam param = (McpParam) paramAnns[0][0];
        assertEquals("page", param.name());
        assertEquals("Page number", param.description());
        assertFalse(param.required());
    }

    @Test
    public void testMcpParamRequiredDefault() throws Exception {
        // McpParam.required() defaults to true
        @McpToolSource
        class TmpSource {
            @McpTool(name = "t", description = "d")
            public void method(@McpParam(name = "id", description = "ID") String id) {}
        }
        Method m = TmpSource.class.getMethod("method", String.class);
        McpParam param = (McpParam) m.getParameterAnnotations()[0][0];
        assertTrue(param.required());
    }

    // --- @McpExpose and @McpIgnore ---

    @McpExpose
    static class ExposedController {
        public void doGet() {}

        @McpIgnore
        public void internalMethod() {}
    }

    @Test
    public void testMcpExposeAnnotationPresent() {
        assertTrue(ExposedController.class.isAnnotationPresent(McpExpose.class));
    }

    @Test
    public void testMcpIgnoreAnnotationOnMethod() throws Exception {
        Method m = ExposedController.class.getMethod("internalMethod");
        assertTrue(m.isAnnotationPresent(McpIgnore.class));
    }

    @Test
    public void testNonIgnoredMethodHasNoMcpIgnore() throws Exception {
        Method m = ExposedController.class.getMethod("doGet");
        assertFalse(m.isAnnotationPresent(McpIgnore.class));
    }

    // --- @McpResourceSource and @McpResource ---

    @McpResourceSource
    static class SampleResourceSource {
        @McpResource(uri = "file:///config.json", name = "config", description = "App config", mimeType = "application/json")
        public void getConfig() {}

        @McpResource(uri = "file:///data.txt", name = "data")
        public void getData() {}
    }

    @Test
    public void testMcpResourceSourceAnnotationPresent() {
        assertTrue(SampleResourceSource.class.isAnnotationPresent(McpResourceSource.class));
    }

    @Test
    public void testMcpResourceAnnotationOnMethod() throws Exception {
        Method m = SampleResourceSource.class.getMethod("getConfig");
        McpResource ann = m.getAnnotation(McpResource.class);
        assertNotNull(ann);
        assertEquals("file:///config.json", ann.uri());
        assertEquals("config", ann.name());
        assertEquals("App config", ann.description());
        assertEquals("application/json", ann.mimeType());
    }

    @Test
    public void testMcpResourceDefaultMimeType() throws Exception {
        Method m = SampleResourceSource.class.getMethod("getData");
        McpResource ann = m.getAnnotation(McpResource.class);
        assertEquals("", ann.mimeType());
        assertEquals("", ann.description());
    }

    // --- @McpPrompt ---

    static class SamplePromptSource {
        @McpPrompt(name = "greeting", description = "Generate a greeting")
        public void greet() {}

        @McpPrompt(name = "summary")
        public void summarize() {}
    }

    @Test
    public void testMcpPromptAnnotationOnMethod() throws Exception {
        Method m = SamplePromptSource.class.getMethod("greet");
        McpPrompt ann = m.getAnnotation(McpPrompt.class);
        assertNotNull(ann);
        assertEquals("greeting", ann.name());
        assertEquals("Generate a greeting", ann.description());
    }

    @Test
    public void testMcpPromptDefaultDescription() throws Exception {
        Method m = SamplePromptSource.class.getMethod("summarize");
        McpPrompt ann = m.getAnnotation(McpPrompt.class);
        assertEquals("", ann.description());
    }
}
