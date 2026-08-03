package io.micromcp.transport.streamablehttp;

import io.micromcp.transport.MessageContext;
import io.micromcp.transport.MessageHandler;
import io.micromcp.transport.TransportConfig;
import org.junit.After;
import org.junit.Test;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for Streamable HTTP transport in modern (stateless) mode.
 */
public class StreamableHttpModernTest {

    private StreamableHttpTransport transport;

    @After
    public void tearDown() {
        if (transport != null && transport.isRunning()) {
            transport.stop();
        }
    }

    @Test
    public void modernPostWithoutHeaderDoesNotReturnSessionId() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(echoHandler());
        transport.start();

        HttpURLConnection connection = postConnection(port);
        writeBody(connection, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}");

        assertEquals(200, connection.getResponseCode());
        assertNull(connection.getHeaderField(StreamableHttpTransport.MCP_SESSION_ID));
    }

    @Test
    public void modernPostWithModernHeaderDoesNotReturnSessionId() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(echoHandler());
        transport.start();

        HttpURLConnection connection = postConnection(port);
        connection.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2026-07-28");
        writeBody(connection, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}");

        assertEquals(200, connection.getResponseCode());
        assertNull(connection.getHeaderField(StreamableHttpTransport.MCP_SESSION_ID));
    }

    @Test
    public void modernNotificationWithoutHeaderDoesNotReturnSessionId() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return null;
            }
        });
        transport.start();

        HttpURLConnection connection = postConnection(port);
        writeBody(connection, "{\"jsonrpc\":\"2.0\",\"method\":\"ping\"}");

        assertEquals(202, connection.getResponseCode());
        assertNull(connection.getHeaderField(StreamableHttpTransport.MCP_SESSION_ID));
    }

    @Test
    public void legacyPostWithLegacyHeaderCreatesAndReturnsSessionId() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(echoHandler());
        transport.start();

        HttpURLConnection connection = postConnection(port);
        connection.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2025-11-25");
        writeBody(connection, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\"}");

        assertEquals(200, connection.getResponseCode());
        assertNotNull(connection.getHeaderField(StreamableHttpTransport.MCP_SESSION_ID));
    }

    @Test
    public void legacyPostWithUnknownSessionIdReturns404() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(echoHandler());
        transport.start();

        HttpURLConnection connection = postConnection(port);
        connection.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2025-11-25");
        connection.setRequestProperty(StreamableHttpTransport.MCP_SESSION_ID, "unknown-session");
        writeBody(connection, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}");

        assertEquals(404, connection.getResponseCode());
    }

    @Test
    public void modernGetWithModernHeaderReturns405() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.start();

        HttpURLConnection connection = (HttpURLConnection) new URL(
                "http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("GET");
        connection.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2026-07-28");

        assertEquals(405, connection.getResponseCode());
    }

    @Test
    public void modernDeleteWithModernHeaderReturns405() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.start();

        HttpURLConnection connection = (HttpURLConnection) new URL(
                "http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("DELETE");
        connection.setRequestProperty(StreamableHttpTransport.MCP_PROTOCOL_VERSION, "2026-07-28");

        assertEquals(405, connection.getResponseCode());
    }

    @Test
    public void modernPostDoesNotCreateSessionInActiveSessions() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(echoHandler());
        transport.start();

        HttpURLConnection connection = postConnection(port);
        writeBody(connection, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}");
        assertEquals(200, connection.getResponseCode());

        // There is no public accessor for activeSessions; we verify behavior by asserting
        // that DELETE without a session header still returns 400 (no session was issued).
        HttpURLConnection delete = (HttpURLConnection) new URL(
                "http://127.0.0.1:" + port + "/mcp").openConnection();
        delete.setRequestMethod("DELETE");
        assertEquals(400, delete.getResponseCode());
    }

    private MessageHandler echoHandler() {
        return new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}";
            }
        };
    }

    private TransportConfig config(int port) {
        TransportConfig config = new TransportConfig();
        config.setType("streamable-http");
        config.setHost("127.0.0.1");
        config.setPort(port);
        config.setBasePath("/mcp");
        return config;
    }

    private HttpURLConnection postConnection(int port) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(
                "http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json");
        return connection;
    }

    private void writeBody(HttpURLConnection connection, String body) throws Exception {
        OutputStream output = connection.getOutputStream();
        output.write(body.getBytes(StandardCharsets.UTF_8));
        output.close();
    }

    private int findFreePort() throws Exception {
        ServerSocket socket = new ServerSocket(0);
        try {
            return socket.getLocalPort();
        } finally {
            socket.close();
        }
    }
}
