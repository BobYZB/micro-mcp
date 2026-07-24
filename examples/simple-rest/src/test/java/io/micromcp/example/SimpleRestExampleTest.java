package io.micromcp.example;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Integration test for the simple-rest example.
 */
public class SimpleRestExampleTest {

    private int restPort;
    private int mcpPort;
    private SimpleRestExample runner;

    @Before
    public void setUp() throws Exception {
        restPort = findFreePort();
        mcpPort = findFreePort();
        runner = SimpleRestExample.start(restPort, mcpPort);
    }

    @After
    public void tearDown() {
        if (runner != null) {
            runner.stop();
        }
    }

    @Test
    public void sampleRestServiceResponds() throws Exception {
        URL url = new URL("http://127.0.0.1:" + restPort + "/api/users/42");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");
        assertEquals(200, connection.getResponseCode());
        String body = readAll(connection.getInputStream());
        assertTrue(body.contains("42"));
        assertTrue(body.contains("Alice"));
    }

    @Test
    public void mcpServerExposesDiscoveredTools() throws Exception {
        HttpURLConnection sse = openSseConnection();
        try {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(sse.getInputStream(), StandardCharsets.UTF_8));

            String postUrl = readEndpointEvent(reader);
            assertNotNull("Expected endpoint event", postUrl);

            postMessage(postUrl, initializeRequest(1));
            String initResponse = waitForMessage(reader, 1);
            assertNotNull("Expected initialize response", initResponse);
            assertTrue("Expected protocolVersion in initialize response",
                    initResponse.contains("protocolVersion"));

            postMessage(postUrl, initializedNotification());

            postMessage(postUrl, toolsListRequest(2));
            String toolsResponse = waitForMessage(reader, 2);
            assertNotNull("Expected tools/list response", toolsResponse);
            assertTrue("Expected users_list tool",
                    toolsResponse.contains("\"name\":\"users_list\""));
            assertTrue("Expected users_getById tool",
                    toolsResponse.contains("\"name\":\"users_getById\""));
        } finally {
            sse.disconnect();
        }
    }

    private HttpURLConnection openSseConnection() throws IOException {
        URL url = new URL("http://127.0.0.1:" + mcpPort + "/mcp/sse");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");
        connection.setRequestProperty("Accept", "text/event-stream");
        connection.setReadTimeout(30000);
        connection.setConnectTimeout(5000);
        connection.setDoInput(true);
        return connection;
    }

    private String readEndpointEvent(BufferedReader reader) throws IOException {
        String event = null;
        String data = null;
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.startsWith("event: ")) {
                event = line.substring(7);
            } else if (line.startsWith("data: ")) {
                data = line.substring(6);
            } else if (line.isEmpty()) {
                if ("endpoint".equals(event)) {
                    return data;
                }
                event = null;
                data = null;
            }
        }
        return null;
    }

    private String waitForMessage(BufferedReader reader, int id) throws IOException {
        String target = "\"id\":" + id;
        String event = null;
        String data = null;
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.startsWith("event: ")) {
                event = line.substring(7);
            } else if (line.startsWith("data: ")) {
                data = line.substring(6);
            } else if (line.isEmpty()) {
                if ("message".equals(event) && data != null && data.contains(target)) {
                    return data;
                }
                event = null;
                data = null;
            }
        }
        return null;
    }

    private void postMessage(String postUrl, String json) throws IOException {
        URL url = new URL(postUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setDoOutput(true);
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(5000);
        OutputStream os = connection.getOutputStream();
        try {
            os.write(json.getBytes(StandardCharsets.UTF_8));
        } finally {
            os.close();
        }
        int code = connection.getResponseCode();
        assertEquals("POST should be accepted", 202, code);
        connection.disconnect();
    }

    private String initializeRequest(int id) {
        return "{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"method\":\"initialize\",\"params\":{"
                + "\"protocolVersion\":\"2024-11-05\",\"capabilities\":{},\"clientInfo\":{\"name\":\"example-test\",\"version\":\"1.0.0\"}"
                + "}}";
    }

    private String initializedNotification() {
        return "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}";
    }

    private String toolsListRequest(int id) {
        return "{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"method\":\"tools/list\"}";
    }

    private static String readAll(InputStream input) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();
        return sb.toString();
    }

    private static int findFreePort() throws Exception {
        ServerSocket socket = new ServerSocket(0);
        try {
            return socket.getLocalPort();
        } finally {
            socket.close();
        }
    }
}
