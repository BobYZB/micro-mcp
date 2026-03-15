package io.micromcp.scanner;

import io.micromcp.core.annotation.*;
import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

public class ClassScanner {

    public ScanResult scan(List<String> basePackages, boolean recursive) {
        return scan(basePackages, recursive, Thread.currentThread().getContextClassLoader());
    }

    public ScanResult scan(List<String> basePackages, boolean recursive, ClassLoader classLoader) {
        List<Class<?>> toolClasses = new ArrayList<Class<?>>();
        List<Class<?>> resourceClasses = new ArrayList<Class<?>>();
        List<Class<?>> promptClasses = new ArrayList<Class<?>>();

        for (String pkg : basePackages) {
            try {
                scanPackage(pkg, recursive, classLoader, toolClasses, resourceClasses, promptClasses);
            } catch (Exception e) {
                // Continue with next package
            }
        }

        return new ScanResult(toolClasses, resourceClasses, promptClasses);
    }

    private void scanPackage(String packageName, boolean recursive, ClassLoader classLoader,
                              List<Class<?>> toolClasses, List<Class<?>> resourceClasses,
                              List<Class<?>> promptClasses) throws Exception {
        String path = packageName.replace('.', '/');
        Enumeration<URL> resources = classLoader.getResources(path);

        while (resources.hasMoreElements()) {
            URL resource = resources.nextElement();
            String protocol = resource.getProtocol();

            if ("file".equals(protocol)) {
                scanDirectory(new File(resource.getFile()), packageName, recursive, classLoader,
                        toolClasses, resourceClasses, promptClasses);
            } else if ("jar".equals(protocol)) {
                scanJar(resource, packageName, recursive, classLoader,
                        toolClasses, resourceClasses, promptClasses);
            }
        }
    }

    private void scanDirectory(File dir, String packageName, boolean recursive, ClassLoader classLoader,
                                List<Class<?>> toolClasses, List<Class<?>> resourceClasses,
                                List<Class<?>> promptClasses) {
        if (!dir.exists() || !dir.isDirectory()) return;

        File[] files = dir.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.isDirectory() && recursive) {
                scanDirectory(file, packageName + "." + file.getName(), recursive, classLoader,
                        toolClasses, resourceClasses, promptClasses);
            } else if (file.getName().endsWith(".class")) {
                String className = packageName + "." + file.getName().substring(0, file.getName().length() - 6);
                processClass(className, classLoader, toolClasses, resourceClasses, promptClasses);
            }
        }
    }

    private void scanJar(URL resource, String packageName, boolean recursive, ClassLoader classLoader,
                         List<Class<?>> toolClasses, List<Class<?>> resourceClasses,
                         List<Class<?>> promptClasses) {
        try {
            String jarPath = resource.getPath().substring(5, resource.getPath().indexOf("!"));
            JarFile jar = new JarFile(jarPath);
            String prefix = packageName.replace('.', '/');

            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String name = entry.getName();

                if (name.startsWith(prefix) && name.endsWith(".class")) {
                    if (!recursive && name.substring(prefix.length() + 1).contains("/")) continue;

                    String className = name.substring(0, name.length() - 6).replace('/', '.');
                    processClass(className, classLoader, toolClasses, resourceClasses, promptClasses);
                }
            }
            jar.close();
        } catch (Exception e) {
            // Ignore
        }
    }

    private void processClass(String className, ClassLoader classLoader,
                               List<Class<?>> toolClasses, List<Class<?>> resourceClasses,
                               List<Class<?>> promptClasses) {
        try {
            Class<?> clazz = Class.forName(className, false, classLoader);

            if (clazz.isAnnotationPresent(McpToolSource.class) || clazz.isAnnotationPresent(McpExpose.class)) {
                toolClasses.add(clazz);
            }
            if (clazz.isAnnotationPresent(McpResourceSource.class)) {
                resourceClasses.add(clazz);
            }

            for (Method method : clazz.getDeclaredMethods()) {
                if (method.isAnnotationPresent(McpPrompt.class)) {
                    if (!promptClasses.contains(clazz)) {
                        promptClasses.add(clazz);
                    }
                    break;
                }
            }
        } catch (Throwable e) {
            // Ignore
        }
    }
}
