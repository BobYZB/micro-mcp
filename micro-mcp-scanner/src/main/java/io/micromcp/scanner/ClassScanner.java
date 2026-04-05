package io.micromcp.scanner;

import io.micromcp.core.annotation.McpExpose;
import io.micromcp.core.annotation.McpPrompt;
import io.micromcp.core.annotation.McpResourceSource;
import io.micromcp.core.annotation.McpToolSource;

import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Scans a base package on the classpath and classifies discovered classes
 * by their MCP annotations into a {@link ScanResult}.
 *
 * <p>Supports both {@code file:} protocol (exploded directories during development)
 * and {@code jar:} protocol (packaged JAR files in production).
 *
 * <p>Classes are loaded with {@code Class.forName(name, false, classLoader)} to avoid
 * triggering static initializers.
 */
public final class ClassScanner {

    private final ClassLoader classLoader;

    public ClassScanner() {
        this.classLoader = Thread.currentThread().getContextClassLoader();
    }

    public ClassScanner(ClassLoader classLoader) {
        this.classLoader = classLoader;
    }

    /**
     * Scans the given base package and returns a classified {@link ScanResult}.
     *
     * @param basePackage the root package to scan (e.g., "io.micromcp.adapter")
     * @return scan result with classified classes
     * @throws IllegalArgumentException if basePackage is null or empty
     */
    public ScanResult scan(String basePackage) throws Exception {
        if (basePackage == null || basePackage.isEmpty()) {
            throw new IllegalArgumentException("basePackage cannot be null or empty");
        }

        List<Class<?>> toolClasses = new ArrayList<Class<?>>();
        List<Class<?>> resourceClasses = new ArrayList<Class<?>>();
        List<Class<?>> promptClasses = new ArrayList<Class<?>>();

        String packagePath = basePackage.replace('.', '/');
        Enumeration<URL> resources = classLoader.getResources(packagePath);

        while (resources.hasMoreElements()) {
            URL resource = resources.nextElement();
            String protocol = resource.getProtocol();

            if ("file".equals(protocol)) {
                File directory = new File(resource.toURI());
                scanDirectory(directory, basePackage, toolClasses, resourceClasses, promptClasses);
            } else if ("jar".equals(protocol)) {
                String jarPath = resource.getPath();
                // jar:file:/path/to/file.jar!/package/path  →  /path/to/file.jar
                String filePath = jarPath.substring(5, jarPath.indexOf('!'));
                scanJar(filePath, packagePath, toolClasses, resourceClasses, promptClasses);
            }
        }

        return new ScanResult(toolClasses, resourceClasses, promptClasses);
    }

    // --- file: protocol ---

    private void scanDirectory(File directory, String packageName,
                               List<Class<?>> toolClasses,
                               List<Class<?>> resourceClasses,
                               List<Class<?>> promptClasses) throws Exception {
        if (!directory.exists() || !directory.isDirectory()) {
            return;
        }

        File[] files = directory.listFiles();
        if (files == null) {
            return;
        }

        for (File file : files) {
            if (file.isDirectory()) {
                scanDirectory(file, packageName + "." + file.getName(),
                        toolClasses, resourceClasses, promptClasses);
            } else if (file.getName().endsWith(".class")) {
                String className = packageName + "." + stripClassSuffix(file.getName());
                classify(className, toolClasses, resourceClasses, promptClasses);
            }
        }
    }

    // --- jar: protocol ---

    private void scanJar(String jarFilePath, String packagePath,
                         List<Class<?>> toolClasses,
                         List<Class<?>> resourceClasses,
                         List<Class<?>> promptClasses) throws Exception {
        JarFile jar = new JarFile(jarFilePath);
        try {
            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String entryName = entry.getName();
                if (entryName.startsWith(packagePath)
                        && entryName.endsWith(".class")
                        && !entry.isDirectory()) {
                    // io/micromcp/foo/Bar.class  →  io.micromcp.foo.Bar
                    String className = entryName.replace('/', '.').replace(".class", "");
                    classify(className, toolClasses, resourceClasses, promptClasses);
                }
            }
        } finally {
            jar.close();
        }
    }

    // --- Classification ---

    private void classify(String className,
                          List<Class<?>> toolClasses,
                          List<Class<?>> resourceClasses,
                          List<Class<?>> promptClasses) {
        try {
            Class<?> clazz = Class.forName(className, false, classLoader);

            if (clazz.isAnnotationPresent(McpToolSource.class)
                    || clazz.isAnnotationPresent(McpExpose.class)) {
                toolClasses.add(clazz);
            }

            if (clazz.isAnnotationPresent(McpResourceSource.class)) {
                resourceClasses.add(clazz);
            }

            if (hasPromptMethod(clazz)) {
                promptClasses.add(clazz);
            }

        } catch (ClassNotFoundException e) {
            // skip — class not loadable with current classloader
        } catch (LinkageError e) {
            // skip — class has unresolvable dependencies
        }
    }

    private boolean hasPromptMethod(Class<?> clazz) {
        for (Method method : clazz.getDeclaredMethods()) {
            if (method.isAnnotationPresent(McpPrompt.class)) {
                return true;
            }
        }
        return false;
    }

    // --- Helpers ---

    private String stripClassSuffix(String fileName) {
        return fileName.substring(0, fileName.length() - ".class".length());
    }
}
