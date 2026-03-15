package io.micromcp.core;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class JsonSchemaTest {

    @Test
    public void testJsonSchemaBasic() {
        JsonSchema schema = new JsonSchema();
        schema.setType("object");
        schema.setDescription("用户对象");
        schema.setRequired(Arrays.asList("name", "age"));

        assertEquals("object", schema.getType());
        assertEquals("用户对象", schema.getDescription());
        assertEquals(2, schema.getRequired().size());
        assertTrue(schema.getRequired().contains("name"));
    }

    @Test
    public void testRequiredImmutable() {
        JsonSchema schema = new JsonSchema();
        schema.setRequired(Arrays.asList("name"));

        try {
            schema.getRequired().add("age");
            fail("Should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException e) {
            // Expected
        }
    }
}
