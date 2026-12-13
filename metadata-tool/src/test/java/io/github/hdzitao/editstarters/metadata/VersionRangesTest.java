package io.github.hdzitao.editstarters.metadata;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class VersionRangesTest {
    @Test
    public void derivesFileNameAndRange() {
        assertEquals("[3.5.0,3.6.0)", VersionRanges.lineRange("3.5.0"));
        assertEquals("metadata_config_3_5_0.json", VersionRanges.fileName("3.5"));
        assertEquals("3.5", VersionRanges.line("3.5.7"));
    }

    @Test
    public void parsesExplicitAndXVersions() {
        assertEquals(new VersionRanges.Version(3, 5, 0), VersionRanges.parse("3.5"));
        assertEquals(new VersionRanges.Version(3, 5, 999), VersionRanges.parse("3.5.x"));
        assertNull(VersionRanges.parse("not-a-version"));
    }

    @Test
    public void rangeContainsOnlyExpectedVersions() {
        VersionRanges.VersionRange range = VersionRanges.parseRange("[3.5.0,3.6.0)");

        assertNotNull(range);
        assertTrue(range.contains(VersionRanges.parse("3.5.0")));
        assertTrue(range.contains(VersionRanges.parse("3.5.9")));
        assertFalse(range.contains(VersionRanges.parse("3.4.9")));
        assertFalse(range.contains(VersionRanges.parse("3.6.0")));

        assertTrue(VersionRanges.parseRange("[2.6.0,3.0.x]")
                .contains(VersionRanges.parse("3.0.5")));
    }

    @Test
    public void adjacentHalfOpenRangesDoNotOverlap() {
        VersionRanges.VersionRange first = VersionRanges.parseRange("[3.5.0,3.6.0)");
        VersionRanges.VersionRange second = VersionRanges.parseRange("[3.6.0,3.7.0)");

        assertFalse(first.overlaps(second));
        assertFalse(second.overlaps(first));
    }

    @Test
    public void overlappingRangesAreDetected() {
        VersionRanges.VersionRange first = VersionRanges.parseRange("[3.5.0,3.6.0)");
        VersionRanges.VersionRange second = VersionRanges.parseRange("[3.5.5,3.6.1)");

        assertTrue(first.overlaps(second));
        assertTrue(second.overlaps(first));
    }
}
