package io.micromcp.transport.stdio;

import io.micromcp.core.McpException;
import io.micromcp.transport.McpTransport;
import io.micromcp.transport.MessageContext;
import io.micromcp.transport.MessageHandler;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Stdio transport for local MCP clients.
 */
public class StdioTransport implements McpTransport {

    private static final String SESSION_ID = "stdio";

    private final BufferedReader input;
    private final PrintWriter output;
    private final AtomicBoolean running = new AtomicBoolean(false);

    private MessageHandler messageHandler;
    private Thread readerThread;

    public StdioTransport() {
        this(System.in, System.out);
    }

    public StdioTransport(InputStream input, OutputStream output) {
        this.input = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
        this.output = new PrintWriter(new OutputStreamWriter(output, StandardCharsets.UTF_8), true);
    }

    @Override
    public void start() throws McpException {
        if (running.compareAndSet(false, true)) {
            readerThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    readLoop();
                }
            }, "micro-mcp-stdio");
            readerThread.setDaemon(true);
            readerThread.start();
        }
    }

    @Override
    public void stop() {
        if (running.compareAndSet(true, false) && readerThread != null) {
            readerThread.interrupt();
            readerThread = null;
        }
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }

    @Override
    public void setMessageHandler(MessageHandler handler) {
        this.messageHandler = handler;
    }

    @Override
    public void sendMessage(String sessionId, String message) {
        synchronized (output) {
            output.println(message);
            output.flush();
        }
    }

    @Override
    public void broadcast(String message) {
        sendMessage(SESSION_ID, message);
    }

    @Override
    public String getType() {
        return "stdio";
    }

    private void readLoop() {
        try {
            String line;
            while (running.get() && (line = input.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                MessageHandler handler = messageHandler;
                if (handler == null) {
                    continue;
                }
                String response = handler.onMessage(new MessageContext(
                        SESSION_ID, line, null, System.currentTimeMillis()));
                if (response != null && !response.isEmpty()) {
                    sendMessage(SESSION_ID, response);
                }
            }
        } catch (IOException e) {
            if (running.get()) {
                sendMessage(SESSION_ID, "{\"jsonrpc\":\"2.0\",\"id\":null,\"error\":{\"code\":-32603,\"message\":\"stdio read failed\"}}");
            }
        } finally {
            running.set(false);
            MessageHandler handler = messageHandler;
            if (handler != null) {
                try {
                    handler.onSessionClosed(SESSION_ID);
                } catch (Exception e) {
                    // ignore errors during shutdown notification
                }
            }
        }
    }
}
