package io.micromcp.scanner;

import io.micromcp.core.annotation.*;
import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class ClassScannerTest {

    @McpToolSource(namespace = "test")
    static class TestToolSource {
        @McpTool(name = "test_tool", description = "Test")
        public void testTool() {}
    }

    @McpExpose
    static class TestExpose {}

    @McpResourceSource
    static class TestResourceSource {}

    static class TestPromptSource {
        @McpPrompt(name = "test_prompt", description = "Test")
        public void testPrompt() {}
    }

    @Test
    public void testScanToolSource() {
        ClassScanner scanner = new ClassScanner();
        ScanResult result = scanner.scan(Arrays.asList("io.micromcp.scanner"), false);

        assertTrue(result.getToolClasses().size() >= 2);
        assertTrue(result.getToolClasses().contains(TestToolSource.class));
        assertTrue(result.getToolClasses().contains(TestExpose.class));
    }

    @Test
    public void testScanResourceSource() {
        ClassScanner scanner = new ClassScanner();
        ScanResult result = scanner.scan(Arrays.asList("io.micromcp.scanner"), false);

        assertTrue(result.getResourceClasses().contains(TestResourceSource.class));
    }

    @Test
    public void testScanPromptSource() {
        ClassScanner scanner = new ClassScanner();
        ScanResult result = scanner.scan(Arrays.asList("io.micromcp.scanner"), false);

        assertTrue(result.getPromptClasses().contains(TestPromptSource.class));
    }

    @Test
    public void testScanResultImmutable() {
        ClassScanner scanner = new ClassScanner();
        ScanResult result = scanner.scan(Arrays.asList("io.micromcp.scanner"), false);

        try {
            result.getToolClasses().add(Object.class);
            fail("Should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException e) {
            // Expected
        }
    }
}
