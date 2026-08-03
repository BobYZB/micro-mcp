package io.micromcp.core;

/**
 * Protocol era classification for MCP.
 *
 * <p>{@link #LEGACY} covers the stateful handshake model (2025-11-25 and earlier).
 * {@link #MODERN} covers the stateless model introduced in 2026-07-28.
 */
public enum ProtocolEra {

    /** Stateful model with initialize/initialized handshake and per-session state. */
    LEGACY,

    /** Stateless model with server/discover and no handshake. */
    MODERN
}
