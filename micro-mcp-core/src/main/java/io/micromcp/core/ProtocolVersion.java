package io.micromcp.core;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses and compares MCP protocol version strings in {@code YYYY-MM-DD} form.
 */
public final class ProtocolVersion implements Comparable<ProtocolVersion> {

    private static final Pattern VERSION_PATTERN = Pattern.compile(
            "^(\\d{4})-(\\d{2})-(\\d{2})$");

    public static final ProtocolVersion V_2024_11_05 = new ProtocolVersion("2024-11-05");
    public static final ProtocolVersion V_2025_06_18 = new ProtocolVersion("2025-06-18");
    public static final ProtocolVersion V_2025_11_25 = new ProtocolVersion("2025-11-25");
    public static final ProtocolVersion V_2026_07_28 = new ProtocolVersion("2026-07-28");

    /** Default modern protocol version used when no version is negotiated. */
    public static final ProtocolVersion DEFAULT_MODERN = V_2026_07_28;

    private static final Set<String> SUPPORTED_VERSIONS = Collections.unmodifiableSet(
            new HashSet<String>(Arrays.asList(
                    V_2024_11_05.value,
                    V_2025_06_18.value,
                    V_2025_11_25.value,
                    V_2026_07_28.value)));

    /** Header name used by HTTP transports to declare the protocol era. */
    public static final String HEADER_NAME = "MCP-Protocol-Version";

    private final String value;
    private final int year;
    private final int month;
    private final int day;

    private ProtocolVersion(String value) {
        this.value = value;
        Matcher matcher = VERSION_PATTERN.matcher(value);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid protocol version: " + value);
        }
        this.year = Integer.parseInt(matcher.group(1));
        this.month = Integer.parseInt(matcher.group(2));
        this.day = Integer.parseInt(matcher.group(3));
    }

    private ProtocolVersion(String value, int year, int month, int day) {
        this.value = value;
        this.year = year;
        this.month = month;
        this.day = day;
    }

    /**
     * Parse a protocol version string.
     *
     * @return the parsed version, or {@code null} if the string is not a valid
     *         {@code YYYY-MM-DD} version
     */
    public static ProtocolVersion parse(String version) {
        if (version == null || version.isEmpty()) {
            return null;
        }
        Matcher matcher = VERSION_PATTERN.matcher(version);
        if (!matcher.matches()) {
            return null;
        }
        int parsedYear = Integer.parseInt(matcher.group(1));
        int parsedMonth = Integer.parseInt(matcher.group(2));
        int parsedDay = Integer.parseInt(matcher.group(3));
        try {
            LocalDate.of(parsedYear, parsedMonth, parsedDay);
        } catch (Exception e) {
            return null;
        }
        return new ProtocolVersion(version, parsedYear, parsedMonth, parsedDay);
    }

    /**
     * Parse a protocol version string, falling back to the given default if invalid.
     */
    public static ProtocolVersion parseOrDefault(String version, ProtocolVersion defaultVersion) {
        ProtocolVersion parsed = parse(version);
        return parsed != null ? parsed : defaultVersion;
    }

    public ProtocolEra getEra() {
        return compareTo(V_2026_07_28) >= 0 ? ProtocolEra.MODERN : ProtocolEra.LEGACY;
    }

    public boolean isSupported() {
        return SUPPORTED_VERSIONS.contains(value);
    }

    public String getValue() {
        return value;
    }

    @Override
    public int compareTo(ProtocolVersion other) {
        if (year != other.year) {
            return Integer.compare(year, other.year);
        }
        if (month != other.month) {
            return Integer.compare(month, other.month);
        }
        return Integer.compare(day, other.day);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ProtocolVersion)) {
            return false;
        }
        ProtocolVersion other = (ProtocolVersion) obj;
        return value.equals(other.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return value;
    }
}
