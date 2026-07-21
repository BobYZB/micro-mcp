package io.micromcp.transport;

import org.junit.Test;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Verifies the transport SPI metadata file is well-formed.
 */
public class TransportFactoryMetadataTest {

    private static final String SERVICE_FILE =
            "META-INF/services/io.micromcp.transport.McpTransportFactory";

    @Test
    public void testServiceFileExistsAndListsLoadableFactories() throws Exception {
        InputStream input = getClass().getClassLoader().getResourceAsStream(SERVICE_FILE);
        if (input == null) {
            fail("Missing SPI service file: " + SERVICE_FILE);
        }

        List<String> lines = new ArrayList<String>();
        BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
        String line;
        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            lines.add(line);
        }
        reader.close();

        assertEquals(3, lines.size());
        for (String className : lines) {
            Class<?> clazz = Class.forName(className);
            assertTrue(className + " must implement McpTransportFactory",
                    McpTransportFactory.class.isAssignableFrom(clazz));
        }
    }
}
