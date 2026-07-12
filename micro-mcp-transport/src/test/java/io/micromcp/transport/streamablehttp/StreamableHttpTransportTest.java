package io.micromcp.transport.streamablehttp;

import io.micromcp.transport.MessageContext;
import io.micromcp.transport.MessageHandler;
import io.micromcp.transport.SecurityConfig;
import io.micromcp.transport.TransportConfig;
import org.junit.After;
import org.junit.Test;

import java.io.OutputStream;
import java.net.Socket;
import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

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

    @Test
    public void testBearerAuthRejectsMissingToken() throws Exception {
        int port = findFreePort();
        TransportConfig config = config(port);
        SecurityConfig security = new SecurityConfig();
        security.setEnabled(true);
        security.setBearerToken("secret");
        config.setSecurity(security);
        transport = new StreamableHttpTransport(config);
        transport.start();

        HttpURLConnection connection = postConnection(port);
        writeBody(connection);

        assertEquals(401, connection.getResponseCode());
    }

    @Test
    public void testBearerAuthAndAllowedOriginPass() throws Exception {
        int port = findFreePort();
        TransportConfig config = config(port);
        SecurityConfig security = new SecurityConfig();
        security.setEnabled(true);
        security.setBearerToken("secret");
        security.setAllowedOrigins(Collections.singletonList("https://client.example"));
        config.setSecurity(security);
        transport = new StreamableHttpTransport(config);
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}";
            }
        });
        transport.start();

        RawResponse response = rawPost(port, "https://client.example", "Bearer secret");

        assertTrue(response.statusLine.contains("200"));
        assertTrue(response.headers.toLowerCase().contains(
                "access-control-allow-origin: https://client.example"));
    }

    @Test
    public void testOriginValidationRejectsUnknownOrigin() throws Exception {
        int port = findFreePort();
        TransportConfig config = config(port);
        SecurityConfig security = new SecurityConfig();
        security.setEnabled(true);
        security.setBearerToken("secret");
        security.setAllowedOrigins(Collections.singletonList("https://client.example"));
        config.setSecurity(security);
        transport = new StreamableHttpTransport(config);
        transport.start();

        RawResponse response = rawPost(port, "https://evil.example", "Bearer secret");

        assertTrue(response.statusLine.contains("403"));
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
        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/mcp").openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json");
        return connection;
    }

    private void writeBody(HttpURLConnection connection) throws Exception {
        OutputStream output = connection.getOutputStream();
        output.write("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}".getBytes(StandardCharsets.UTF_8));
        output.close();
    }

    private RawResponse rawPost(int port, String origin, String authorization) throws Exception {
        String body = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}";
        Socket socket = new Socket("127.0.0.1", port);
        try {
            OutputStream output = socket.getOutputStream();
            String request = "POST /mcp HTTP/1.1\r\n"
                    + "Host: 127.0.0.1:" + port + "\r\n"
                    + "Content-Type: application/json\r\n"
                    + "Content-Length: " + body.getBytes(StandardCharsets.UTF_8).length + "\r\n"
                    + "Origin: " + origin + "\r\n"
                    + "Authorization: " + authorization + "\r\n"
                    + "Connection: close\r\n"
                    + "\r\n"
                    + body;
            output.write(request.getBytes(StandardCharsets.UTF_8));
            output.flush();

            byte[] buffer = new byte[4096];
            int read = socket.getInputStream().read(buffer);
            String response = read > 0 ? new String(buffer, 0, read, StandardCharsets.UTF_8) : "";
            String[] parts = response.split("\\r?\\n", 2);
            return new RawResponse(parts.length > 0 ? parts[0] : "", response);
        } finally {
            socket.close();
        }
    }

    private static final class RawResponse {
        private final String statusLine;
        private final String headers;

        private RawResponse(String statusLine, String headers) {
            this.statusLine = statusLine;
            this.headers = headers;
        }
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
