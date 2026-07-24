package io.micromcp.adapter.rest;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class RestToolNameGeneratorTest {

    @Test
    public void testGetCollectionReturnsList() {
        assertEquals("users_list", RestToolNameGenerator.generate("GET", "/api/users"));
    }

    @Test
    public void testGetItemReturnsGetById() {
        assertEquals("users_getById", RestToolNameGenerator.generate("GET", "/api/users/{id}"));
    }

    @Test
    public void testPostCollectionReturnsCreate() {
        assertEquals("users_create", RestToolNameGenerator.generate("POST", "/api/users"));
    }

    @Test
    public void testPutItemReturnsUpdateById() {
        assertEquals("users_updateById", RestToolNameGenerator.generate("PUT", "/api/users/{id}"));
    }

    @Test
    public void testDeleteItemReturnsDeleteById() {
        assertEquals("users_deleteById", RestToolNameGenerator.generate("DELETE", "/api/users/{id}"));
    }

    @Test
    public void testPatchItemReturnsUpdateById() {
        assertEquals("users_updateById", RestToolNameGenerator.generate("PATCH", "/api/users/{id}"));
    }

    @Test
    public void testPostItemReturnsCreateById() {
        assertEquals("users_createById", RestToolNameGenerator.generate("POST", "/api/users/{id}"));
    }

    @Test
    public void testNestedPath() {
        assertEquals("orders_items_delete", RestToolNameGenerator.generate("DELETE", "/orders/{id}/items"));
    }

    @Test
    public void testNoApiPrefix() {
        assertEquals("users_list", RestToolNameGenerator.generate("GET", "/users"));
    }

    @Test
    public void testOnlyApiPrefix() {
        assertEquals("api_list", RestToolNameGenerator.generate("GET", "/api"));
    }

    @Test
    public void testParamNameCamelCase() {
        assertEquals("users_getByUserId", RestToolNameGenerator.generate("GET", "/api/users/{userId}"));
    }

    @Test
    public void testParamNameWithHyphen() {
        assertEquals("users_getByUserId", RestToolNameGenerator.generate("GET", "/api/users/{user-id}"));
    }

    @Test
    public void testParamNameWithRegex() {
        assertEquals("users_getById", RestToolNameGenerator.generate("GET", "/api/users/{id:\\d+}"));
    }

    @Test
    public void testRootPath() {
        assertEquals("root_list", RestToolNameGenerator.generate("GET", "/"));
    }

    @Test
    public void testInvalidCharsInSegments() {
        assertEquals("user_profiles_list", RestToolNameGenerator.generate("GET", "/api/user-profiles"));
    }

    @Test
    public void testSanitizeCollapsesAndTrimsUnderscores() {
        assertEquals("create_user", RestToolNameGenerator.sanitize("create--user"));
        assertEquals("create_user", RestToolNameGenerator.sanitize("__create--user__"));
        assertEquals("openapi_tool", RestToolNameGenerator.sanitize(""));
    }
}
