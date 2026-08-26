package io.micromcp.core;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Tests for {@link ProtocolVersion} parsing, comparison, and era classification.
 */
public class ProtocolVersionTest {

    @Test
    public void parseKnownVersionsReturnsCorrectValue() {
        assertEquals("2024-11-05", ProtocolVersion.parse("2024-11-05").toString());
        assertEquals("2025-06-18", ProtocolVersion.parse("2025-06-18").toString());
        assertEquals("2025-11-25", ProtocolVersion.parse("2025-11-25").toString());
        assertEquals("2026-07-28", ProtocolVersion.parse("2026-07-28").toString());
    }

    @Test
    public void parseUnknownVersionReturnsNull() {
        assertTrue(ProtocolVersion.parse("not-a-version") == null);
        assertTrue(ProtocolVersion.parse("2026-99-99") == null);
        assertTrue(ProtocolVersion.parse("") == null);
    }

    @Test
    public void parseInvalidCalendarDateReturnsNull() {
        assertTrue(ProtocolVersion.parse("2026-02-31") == null);
        assertTrue(ProtocolVersion.parse("2025-04-31") == null);
        assertTrue(ProtocolVersion.parse("2024-02-30") == null);
    }

    @Test
    public void eraClassificationIsCorrect() {
        assertEquals(ProtocolEra.LEGACY, ProtocolVersion.parse("2024-11-05").getEra());
        assertEquals(ProtocolEra.LEGACY, ProtocolVersion.parse("2025-06-18").getEra());
        assertEquals(ProtocolEra.LEGACY, ProtocolVersion.parse("2025-11-25").getEra());
        assertEquals(ProtocolEra.MODERN, ProtocolVersion.parse("2026-07-28").getEra());
    }

    @Test
    public void comparisonOrdersVersionsChronologically() {
        assertTrue(ProtocolVersion.parse("2024-11-05").compareTo(ProtocolVersion.parse("2025-11-25")) < 0);
        assertTrue(ProtocolVersion.parse("2025-11-25").compareTo(ProtocolVersion.parse("2024-11-05")) > 0);
        assertEquals(0, ProtocolVersion.parse("2025-11-25").compareTo(ProtocolVersion.parse("2025-11-25")));
        assertTrue(ProtocolVersion.parse("2026-07-28").compareTo(ProtocolVersion.parse("2025-11-25")) > 0);
    }

    @Test
    public void modernBoundaryIncludesFutureVersions() {
        ProtocolVersion future = ProtocolVersion.parse("2027-01-01");
        assertEquals(ProtocolEra.MODERN, future.getEra());
    }

    @Test
    public void constantsExposeExpectedValues() {
        assertEquals("2024-11-05", ProtocolVersion.V_2024_11_05.toString());
        assertEquals("2025-06-18", ProtocolVersion.V_2025_06_18.toString());
        assertEquals("2025-11-25", ProtocolVersion.V_2025_11_25.toString());
        assertEquals("2026-07-28", ProtocolVersion.V_2026_07_28.toString());
        assertEquals(ProtocolVersion.V_2026_07_28.toString(), ProtocolVersion.DEFAULT_MODERN.toString());
    }

    @Test
    public void supportedVersionsRecognized() {
        assertTrue(ProtocolVersion.parse("2024-11-05").isSupported());
        assertTrue(ProtocolVersion.parse("2025-06-18").isSupported());
        assertTrue(ProtocolVersion.parse("2025-11-25").isSupported());
        assertTrue(ProtocolVersion.parse("2026-07-28").isSupported());
        assertFalse(ProtocolVersion.parse("2023-01-01").isSupported());
    }
}
