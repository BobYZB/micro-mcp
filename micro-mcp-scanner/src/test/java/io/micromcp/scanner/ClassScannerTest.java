package io.micromcp.scanner;

import io.micromcp.core.annotation.McpExpose;
import io.micromcp.core.annotation.McpToolSource;
import io.micromcp.scanner.fixture.empty.PlainService;
import io.micromcp.scanner.fixture.mixed.MultiAnnotatedClass;
import io.micromcp.scanner.fixture.prompts.GreetingPromptSource;
import io.micromcp.scanner.fixture.resources.ConfigResourceSource;
import io.micromcp.scanner.fixture.tools.OrderController;
import io.micromcp.scanner.fixture.tools.UserToolSource;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for ClassScanner — verifies package scanning and annotation-based classification.
 */
public class ClassScannerTest {

    private ClassScanner scanner;

    @Before
    public void setUp() {
        scanner = new ClassScanner();
    }

    // --- ScanResult: toolClasses ---

    @Test
    public void testScanFindsAtMcpToolSourceClass() throws Exception {
        ScanResult result = scanner.scan("io.micromcp.scanner.fixture.tools");

        assertTrue(containsClass(result.getToolClasses(), UserToolSource.class));
    }

    @Test
    public void testScanFindsAtMcpExposeClass() throws Exception {
        ScanResult result = scanner.scan("io.micromcp.scanner.fixture.tools");

        assertTrue(containsClass(result.getToolClasses(), OrderController.class));
    }

    @Test
    public void testToolClassesContainsBothAnnotationTypes() throws Exception {
        ScanResult result = scanner.scan("io.micromcp.scanner.fixture.tools");

        assertEquals(2, result.getToolClasses().size());
    }

    // --- ScanResult: resourceClasses ---

    @Test
    public void testScanFindsAtMcpResourceSourceClass() throws Exception {
        ScanResult result = scanner.scan("io.micromcp.scanner.fixture.resources");

        assertTrue(containsClass(result.getResourceClasses(), ConfigResourceSource.class));
        assertEquals(1, result.getResourceClasses().size());
    }

    // --- ScanResult: promptClasses ---

    @Test
    public void testScanFindsClassWithAtMcpPromptMethod() throws Exception {
        ScanResult result = scanner.scan("io.micromcp.scanner.fixture.prompts");

        assertTrue(containsClass(result.getPromptClasses(), GreetingPromptSource.class));
        assertEquals(1, result.getPromptClasses().size());
    }

    // --- Plain class ignored ---

    @Test
    public void testPlainClassNotIncludedInAnyList() throws Exception {
        ScanResult result = scanner.scan("io.micromcp.scanner.fixture.empty");

        assertFalse(containsClass(result.getToolClasses(), PlainService.class));
        assertFalse(containsClass(result.getResourceClasses(), PlainService.class));
        assertFalse(containsClass(result.getPromptClasses(), PlainService.class));
    }

    @Test
    public void testEmptyPackageReturnsEmptyScanResult() throws Exception {
        ScanResult result = scanner.scan("io.micromcp.scanner.fixture.empty");

        assertNotNull(result);
        assertTrue(result.getToolClasses().isEmpty());
        assertTrue(result.getResourceClasses().isEmpty());
        assertTrue(result.getPromptClasses().isEmpty());
    }

    // --- Multi-annotated class ---

    @Test
    public void testMultiAnnotatedClassAppearsInMultipleLists() throws Exception {
        ScanResult result = scanner.scan("io.micromcp.scanner.fixture.mixed");

        assertTrue(containsClass(result.getToolClasses(), MultiAnnotatedClass.class));
        assertTrue(containsClass(result.getResourceClasses(), MultiAnnotatedClass.class));
        assertTrue(containsClass(result.getPromptClasses(), MultiAnnotatedClass.class));
    }

    // --- Recursive sub-package scanning ---

    @Test
    public void testScanIsRecursiveAcrossSubPackages() throws Exception {
        ScanResult result = scanner.scan("io.micromcp.scanner.fixture");

        // tools sub-package
        assertTrue(containsClass(result.getToolClasses(), UserToolSource.class));
        assertTrue(containsClass(result.getToolClasses(), OrderController.class));
        // resources sub-package
        assertTrue(containsClass(result.getResourceClasses(), ConfigResourceSource.class));
        // prompts sub-package
        assertTrue(containsClass(result.getPromptClasses(), GreetingPromptSource.class));
        // plain class not included
        assertFalse(containsClass(result.getToolClasses(), PlainService.class));
    }

    // --- ScanResult immutability ---

    @Test
    public void testScanResultToolClassesIsImmutable() throws Exception {
        ScanResult result = scanner.scan("io.micromcp.scanner.fixture.tools");
        try {
            result.getToolClasses().clear();
        } catch (UnsupportedOperationException e) {
            // expected for unmodifiable list
        }
        // original list must still have content
        assertFalse(result.getToolClasses().isEmpty());
    }

    @Test
    public void testScanResultResourceClassesIsImmutable() throws Exception {
        ScanResult result = scanner.scan("io.micromcp.scanner.fixture.resources");
        try {
            result.getResourceClasses().clear();
        } catch (UnsupportedOperationException e) {
            // expected
        }
        assertFalse(result.getResourceClasses().isEmpty());
    }

    @Test
    public void testScanResultPromptClassesIsImmutable() throws Exception {
        ScanResult result = scanner.scan("io.micromcp.scanner.fixture.prompts");
        try {
            result.getPromptClasses().clear();
        } catch (UnsupportedOperationException e) {
            // expected
        }
        assertFalse(result.getPromptClasses().isEmpty());
    }

    // --- Edge cases ---

    @Test(expected = IllegalArgumentException.class)
    public void testNullPackageThrowsException() throws Exception {
        scanner.scan(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testEmptyPackageStringThrowsException() throws Exception {
        scanner.scan("");
    }

    @Test
    public void testNonExistentPackageReturnsEmptyScanResult() throws Exception {
        ScanResult result = scanner.scan("io.micromcp.scanner.nonexistent.pkg");

        assertNotNull(result);
        assertTrue(result.getToolClasses().isEmpty());
        assertTrue(result.getResourceClasses().isEmpty());
        assertTrue(result.getPromptClasses().isEmpty());
    }

    @Test
    public void testScanDoesNotTriggerStaticInitializer() throws Exception {
        // StaticInitTrackerClass.initialized is set in static block.
        // If ClassScanner uses Class.forName(name, false, loader), it won't be set.
        StaticInitTrackerClass.initialized = false;

        scanner.scan("io.micromcp.scanner");

        assertFalse("Static initializer should not have been triggered",
                StaticInitTrackerClass.initialized);
    }

    // --- Helper ---

    private boolean containsClass(List<Class<?>> classes, Class<?> target) {
        for (Class<?> c : classes) {
            if (c.equals(target)) {
                return true;
            }
        }
        return false;
    }
}
