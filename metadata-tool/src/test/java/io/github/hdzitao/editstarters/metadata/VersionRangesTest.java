package io.github.hdzitao.editstarters.metadata;

import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import static org.junit.Assert.*;

public class VersionRangesTest {
    @Test
    public void derivesFileNameAndRange() {
        assertEquals("[3.5.0,3.6.0)", VersionRanges.lineRange("3.5.0"));
        assertEquals("metadata_config_3_5_0.json", VersionRanges.fileName("3.5"));
        assertEquals("3.5", VersionRanges.line("3.5.7"));
    }

    @Test
    public void parsesExplicitAndXVersions() {
        assertEquals(Versions.parse("3.5.0"), VersionRanges.parse("3.5"));
        assertEquals(Versions.parse("3.5.x"), VersionRanges.parse("3.5.x"));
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

    @Test
    public void qualifiersAndOpenEndedRangesFollowPluginSemantics() {
        VersionRanges.VersionRange milestone = VersionRanges.parseRange("[4.3.0-M1,4.3.0)");
        assertNotNull(milestone);
        assertTrue(milestone.contains(Versions.parse("4.3.0-M1")));
        assertFalse(milestone.contains(Versions.parse("4.3.0")));

        VersionRanges.VersionRange openEnded = VersionRanges.parseRange("4.0.0");
        assertNotNull(openEnded);
        assertTrue(openEnded.contains(Versions.parse("4.5.0")));
    }
}
