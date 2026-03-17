package io.micromcp.scanner;

import io.micromcp.core.annotation.*;
import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;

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

    @McpToolSource(namespace = "ns")
    @McpResourceSource
    static class MultiAnnotatedClass {
        @McpTool(name = "multi_tool", description = "Multi")
        public void tool() {}
    }

    static class NoAnnotationClass {
        public void someMethod() {}
    }

    // --- 基本扫描 ---

    @Test
    public void testScanToolSource() {
        ClassScanner scanner = new ClassScanner();
        ScanResult result = scanner.scan(Arrays.asList("io.micromcp.scanner"), false);
        assertTrue(result.getToolClasses().contains(TestToolSource.class));
    }

    @Test
    public void testScanExposeClass() {
        ClassScanner scanner = new ClassScanner();
        ScanResult result = scanner.scan(Arrays.asList("io.micromcp.scanner"), false);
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
    public void testNoAnnotationClassNotIncluded() {
        ClassScanner scanner = new ClassScanner();
        ScanResult result = scanner.scan(Arrays.asList("io.micromcp.scanner"), false);
        assertFalse(result.getToolClasses().contains(NoAnnotationClass.class));
        assertFalse(result.getResourceClasses().contains(NoAnnotationClass.class));
        assertFalse(result.getPromptClasses().contains(NoAnnotationClass.class));
    }

    @Test
    public void testMultiAnnotatedClassAppearsInBothLists() {
        ClassScanner scanner = new ClassScanner();
        ScanResult result = scanner.scan(Arrays.asList("io.micromcp.scanner"), false);
        assertTrue(result.getToolClasses().contains(MultiAnnotatedClass.class));
        assertTrue(result.getResourceClasses().contains(MultiAnnotatedClass.class));
    }

    // --- 不可变结果 ---

    @Test
    public void testToolClassesImmutable() {
        ClassScanner scanner = new ClassScanner();
        ScanResult result = scanner.scan(Arrays.asList("io.micromcp.scanner"), false);
        try {
            result.getToolClasses().add(Object.class);
            fail("Should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException e) {
            // expected
        }
    }

    @Test
    public void testResourceClassesImmutable() {
        ClassScanner scanner = new ClassScanner();
        ScanResult result = scanner.scan(Arrays.asList("io.micromcp.scanner"), false);
        try {
            result.getResourceClasses().add(Object.class);
            fail("Should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException e) {
            // expected
        }
    }

    @Test
    public void testPromptClassesImmutable() {
        ClassScanner scanner = new ClassScanner();
        ScanResult result = scanner.scan(Arrays.asList("io.micromcp.scanner"), false);
        try {
            result.getPromptClasses().add(Object.class);
            fail("Should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException e) {
            // expected
        }
    }

    // --- 空包 ---

    @Test
    public void testEmptyPackageReturnsEmptyResult() {
        ClassScanner scanner = new ClassScanner();
        ScanResult result = scanner.scan(Arrays.asList("io.micromcp.nonexistent.pkg"), false);
        assertNotNull(result);
        assertTrue(result.getToolClasses().isEmpty());
        assertTrue(result.getResourceClasses().isEmpty());
        assertTrue(result.getPromptClasses().isEmpty());
    }

    @Test
    public void testEmptyPackageListReturnsEmptyResult() {
        ClassScanner scanner = new ClassScanner();
        ScanResult result = scanner.scan(Collections.emptyList(), false);
        assertNotNull(result);
        assertTrue(result.getToolClasses().isEmpty());
    }

    // --- ClassLoader 重载 ---

    @Test
    public void testScanWithExplicitClassLoader() {
        ClassScanner scanner = new ClassScanner();
        ScanResult result = scanner.scan(
            Arrays.asList("io.micromcp.scanner"),
            false,
            Thread.currentThread().getContextClassLoader()
        );
        assertTrue(result.getToolClasses().contains(TestToolSource.class));
    }
}
