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
import static org.junit.Assert.assertTrue;

public class StreamableHttpTransportTest {

    private StreamableHttpTransport transport;

    @After
    public void tearDown() {
        if (transport != null && transport.isRunning()) {
            transport.stop();
        }
    }

    @Test
    public void testStartsAndStops() throws Exception {
        transport = new StreamableHttpTransport(config(findFreePort()));
        transport.start();

        assertTrue(transport.isRunning());

        transport.stop();
        assertTrue(!transport.isRunning());
    }

    @Test
    public void testPostReturnsJsonRpcResponse() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{\"ok\":true}}";
            }
        });
        transport.start();

        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json");
        OutputStream output = connection.getOutputStream();
        output.write("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}".getBytes(StandardCharsets.UTF_8));
        output.close();

        assertEquals(200, connection.getResponseCode());
        assertEquals("application/json; charset=UTF-8", connection.getHeaderField("Content-Type"));
    }

    @Test
    public void testGetOpensSseStream() throws Exception {
        int port = findFreePort();
        transport = new StreamableHttpTransport(config(port));
        transport.start();

        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("GET");

        assertEquals(200, connection.getResponseCode());
        assertEquals("text/event-stream; charset=UTF-8", connection.getHeaderField("Content-Type"));
        connection.disconnect();
    }

    private TransportConfig config(int port) {
        TransportConfig config = new TransportConfig();
        config.setType("streamable-http");
        config.setHost("127.0.0.1");
        config.setPort(port);
        config.setBasePath("/mcp");
        return config;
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
