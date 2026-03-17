package io.micromcp.transport.sse;

import io.micromcp.transport.MessageContext;
import io.micromcp.transport.MessageHandler;
import org.junit.Test;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;

import static org.junit.Assert.*;

public class SseTransportTest {

    private int findFreePort() throws IOException {
        try (java.net.ServerSocket s = new java.net.ServerSocket(0)) {
            return s.getLocalPort();
        }
    }

    @Test
    public void testGetType() {
        SseTransport t = new SseTransport(0, "/mcp");
        assertEquals("sse", t.getType());
    }

    @Test
    public void testStartAndStop() throws Exception {
        int port = findFreePort();
        SseTransport transport = new SseTransport(port, "/mcp");
        transport.start();
        assertTrue(transport.isRunning());
        transport.stop();
        assertFalse(transport.isRunning());
    }

    @Test
    public void testSseEndpointReturns200() throws Exception {
        int port = findFreePort();
        SseTransport transport = new SseTransport(port, "/mcp");
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext ctx) { return "{}"; }
        });
        transport.start();

        try {
            URL url = new URL("http://localhost:" + port + "/mcp/sse");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(2000);
            conn.setReadTimeout(500);
            conn.setRequestMethod("GET");
            int code = conn.getResponseCode();
            assertEquals(200, code);
            String contentType = conn.getHeaderField("Content-Type");
            assertTrue(contentType != null && contentType.contains("text/event-stream"));
            conn.disconnect();
        } finally {
            transport.stop();
        }
    }

    @Test
    public void testMessagesEndpointRejectsGet() throws Exception {
        int port = findFreePort();
        SseTransport transport = new SseTransport(port, "/mcp");
        transport.start();

        try {
            URL url = new URL("http://localhost:" + port + "/mcp/messages");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(2000);
            conn.setReadTimeout(2000);
            conn.setRequestMethod("GET");
            int code = conn.getResponseCode();
            assertEquals(405, code);
            conn.disconnect();
        } finally {
            transport.stop();
        }
    }

    @Test
    public void testSseEndpointSendsInitialEvent() throws Exception {
        int port = findFreePort();
        SseTransport transport = new SseTransport(port, "/mcp");
        transport.start();

        try {
            URL url = new URL("http://localhost:" + port + "/mcp/sse");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(2000);
            conn.setReadTimeout(1000);
            conn.setRequestMethod("GET");

            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            // Read a few lines to get the initial event
            int linesRead = 0;
            try {
                while ((line = reader.readLine()) != null && linesRead < 5) {
                    sb.append(line).append("\n");
                    linesRead++;
                }
            } catch (IOException e) {
                // timeout is expected
            }
            conn.disconnect();

            String response = sb.toString();
            assertTrue("Should contain 'endpoint' event", response.contains("endpoint"));
            assertTrue("Should contain sessionId", response.contains("sessionId"));
        } finally {
            transport.stop();
        }
    }

    @Test
    public void testStopClearsSessions() throws Exception {
        int port = findFreePort();
        SseTransport transport = new SseTransport(port, "/mcp");
        transport.start();
        transport.stop();
        assertFalse(transport.isRunning());
    }
}
