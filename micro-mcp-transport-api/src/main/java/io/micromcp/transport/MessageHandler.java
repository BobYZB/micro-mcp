package io.micromcp.transport;

@FunctionalInterface
public interface MessageHandler {
    String onMessage(MessageContext context);
}
