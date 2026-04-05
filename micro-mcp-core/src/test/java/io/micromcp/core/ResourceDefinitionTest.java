package io.micromcp.core;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for ResourceDefinition domain model.
 */
public class ResourceDefinitionTest {

    // --- Happy path ---

    @Test
    public void testBuildWithAllFields() {
        ResourceReader reader = uri -> ResourceContent.text(uri, "hello");

        ResourceDefinition def = ResourceDefinition.builder()
                .uri("file:///config.json")
                .name("config")
                .description("App config file")
                .mimeType("application/json")
                .reader(reader)
                .build();

        assertEquals("file:///config.json", def.getUri());
        assertEquals("config", def.getName());
        assertEquals("App config file", def.getDescription());
        assertEquals("application/json", def.getMimeType());
        assertNotNull(def.getReader());
    }

    @Test
    public void testBuildWithMinimalFields() {
        ResourceDefinition def = ResourceDefinition.builder()
                .uri("file:///data.txt")
                .name("data")
                .build();

        assertEquals("file:///data.txt", def.getUri());
        assertEquals("data", def.getName());
        assertNull(def.getMimeType());
        assertNull(def.getReader());
    }

    // --- Edge cases ---

    @Test(expected = IllegalArgumentException.class)
    public void testUriCannotBeNull() {
        ResourceDefinition.builder()
                .uri(null)
                .name("res")
                .build();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testUriCannotBeEmpty() {
        ResourceDefinition.builder()
                .uri("")
                .name("res")
                .build();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNameCannotBeNull() {
        ResourceDefinition.builder()
                .uri("file:///x")
                .name(null)
                .build();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testBuildRequiresUri() {
        ResourceDefinition.builder()
                .name("res")
                .build();
    }
}
