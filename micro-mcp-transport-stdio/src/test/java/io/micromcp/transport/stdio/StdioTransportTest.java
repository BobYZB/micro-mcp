package io.micromcp.transport.stdio;

import io.micromcp.transport.MessageContext;
import io.micromcp.transport.MessageHandler;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.*;

import static org.junit.Assert.*;

public class StdioTransportTest {

    private InputStream origIn;
    private PrintStream origOut;

    @Before
    public void saveStreams() {
        origIn = System.in;
        origOut = System.out;
    }

    @After
    public void restoreStreams() {
        System.setIn(origIn);
        System.setOut(origOut);
    }

    @Test
    public void testGetType() {
        StdioTransport t = new StdioTransport();
        assertEquals("stdio", t.getType());
    }

    @Test
    public void testStartSetsRunning() throws Exception {
        PipedOutputStream pos = new PipedOutputStream();
        PipedInputStream pis = new PipedInputStream(pos);
        System.setIn(pis);

        StdioTransport transport = new StdioTransport();
        transport.start();
        assertTrue(transport.isRunning());
        transport.stop();
        pos.close();
    }

    @Test
    public void testStopClearsRunning() throws Exception {
        PipedOutputStream pos = new PipedOutputStream();
        PipedInputStream pis = new PipedInputStream(pos);
        System.setIn(pis);

        StdioTransport transport = new StdioTransport();
        transport.start();
        transport.stop();
        assertFalse(transport.isRunning());
        pos.close();
    }

    @Test
    public void testMessageHandlerReceivesInput() throws Exception {
        PipedOutputStream pos = new PipedOutputStream();
        PipedInputStream pis = new PipedInputStream(pos);
        System.setIn(pis);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        System.setOut(new PrintStream(baos, true));

        StdioTransport transport = new StdioTransport();

        final String[] received = {null};
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                received[0] = context.getRawMessage();
                return "pong";
            }
        });

        transport.start();
        pos.write("{\"jsonrpc\":\"2.0\"}\n".getBytes());
        pos.flush();
        Thread.sleep(200);
        transport.stop();
        pos.close();

        assertEquals("{\"jsonrpc\":\"2.0\"}", received[0]);
    }

    @Test
    public void testResponseWrittenToOutput() throws Exception {
        PipedOutputStream pos = new PipedOutputStream();
        PipedInputStream pis = new PipedInputStream(pos);
        System.setIn(pis);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        System.setOut(new PrintStream(baos, true));

        StdioTransport transport = new StdioTransport();
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                return "response_data";
            }
        });

        transport.start();
        pos.write("input_line\n".getBytes());
        pos.flush();
        Thread.sleep(200);
        transport.stop();
        pos.close();

        assertTrue(baos.toString().contains("response_data"));
    }

    @Test
    public void testSessionIdIsStdio() throws Exception {
        PipedOutputStream pos = new PipedOutputStream();
        PipedInputStream pis = new PipedInputStream(pos);
        System.setIn(pis);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        System.setOut(new PrintStream(baos, true));

        StdioTransport transport = new StdioTransport();

        final String[] sessionId = {null};
        transport.setMessageHandler(new MessageHandler() {
            @Override
            public String onMessage(MessageContext context) {
                sessionId[0] = context.getSessionId();
                return null;
            }
        });

        transport.start();
        pos.write("hello\n".getBytes());
        pos.flush();
        Thread.sleep(200);
        transport.stop();
        pos.close();

        assertEquals("stdio", sessionId[0]);
    }
}
