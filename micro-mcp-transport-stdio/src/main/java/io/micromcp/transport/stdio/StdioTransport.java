package io.micromcp.transport.stdio;

import io.micromcp.core.McpException;
import io.micromcp.transport.*;

import java.io.*;

public class StdioTransport implements McpTransport {
    private MessageHandler handler;
    private volatile boolean running = false;
    private Thread readerThread;
    private final PrintWriter writer;

    public StdioTransport() {
        this.writer = new PrintWriter(System.out, true);
    }

    @Override
    public void start() throws McpException {
        running = true;
        readerThread = new Thread(() -> {
            BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
            try {
                String line;
                while (running && (line = reader.readLine()) != null) {
                    if (handler != null) {
                        MessageContext context = new MessageContext();
                        context.setSessionId("stdio");
                        context.setRawMessage(line);
                        String response = handler.onMessage(context);
                        if (response != null) {
                            writer.println(response);
                        }
                    }
                }
            } catch (IOException e) {
                if (running) {
                    // Log error
                }
            }
        });
        readerThread.start();
    }

    @Override
    public void stop() {
        running = false;
        if (readerThread != null) {
            readerThread.interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public void setMessageHandler(MessageHandler handler) {
        this.handler = handler;
    }

    @Override
    public void sendMessage(String sessionId, String message) {
        writer.println(message);
    }

    @Override
    public void broadcast(String message) {
        writer.println(message);
    }

    @Override
    public String getType() {
        return "stdio";
    }
}
