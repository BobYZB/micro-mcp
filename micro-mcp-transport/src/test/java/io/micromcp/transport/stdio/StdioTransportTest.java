package io.micromcp.transport.stdio;

import io.micromcp.transport.MessageContext;
import io.micromcp.transport.MessageHandler;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class StdioTransportTest {

    @Test
    public void testSendMessageWritesLine() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        StdioTransport transport = new StdioTransport(
                new ByteArrayInputStream(new byte[0]), output);

        transport.sendMessage("stdio", "{\"ok\":true}");

        assertTrue(new String(output.toByteArray(), StandardCharsets.UTF_8).contains("{\"ok\":true}\n"));
    }

    @Test
    public void testStartReadsInputAndWritesResponse() throws Exception {
        PipedOutputStream inputWriter = new PipedOutputStream();
        PipedInputStream input = new PipedInputStream(inputWriter);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        final CountDownLatch handled = new CountDownLatch(1);
        StdioTransport transport = new StdioTransport(input, output);
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                handled.countDown();
                return "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}";
            }
        });

        transport.start();
        inputWriter.write("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}\n".getBytes(StandardCharsets.UTF_8));
        inputWriter.flush();

        assertTrue(handled.await(2, TimeUnit.SECONDS));
        assertTrue(awaitOutput(output, "\"result\""));
        transport.stop();
        assertFalse(transport.isRunning());
    }

    @Test
    public void testEofStopsTransport() throws Exception {
        StdioTransport transport = new StdioTransport(
                new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream());
        transport.start();

        long deadline = System.currentTimeMillis() + 2000;
        while (transport.isRunning() && System.currentTimeMillis() < deadline) {
            Thread.sleep(50);
        }

        assertFalse("Transport should stop after stdin EOF", transport.isRunning());
    }

    @Test
    public void testEofNotifiesSessionClosed() throws Exception {
        final CountDownLatch closed = new CountDownLatch(1);
        final AtomicReference<String> closedSessionId = new AtomicReference<String>();
        StdioTransport transport = new StdioTransport(
                new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream());
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return null;
            }

            @Override
            public void onSessionClosed(String sessionId) {
                closedSessionId.set(sessionId);
                closed.countDown();
            }
        });
        transport.start();

        assertTrue("onSessionClosed should be invoked after stdin EOF",
                closed.await(2, TimeUnit.SECONDS));
        assertEquals("stdio", closedSessionId.get());
    }

    private boolean awaitOutput(ByteArrayOutputStream output, String expected) throws Exception {
        long deadline = System.currentTimeMillis() + 2000;
        while (System.currentTimeMillis() < deadline) {
            if (new String(output.toByteArray(), StandardCharsets.UTF_8).contains(expected)) {
                return true;
            }
            Thread.sleep(10);
        }
        return false;
    }
}
