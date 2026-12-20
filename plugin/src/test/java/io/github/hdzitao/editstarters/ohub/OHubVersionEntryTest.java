package io.github.hdzitao.editstarters.ohub;

import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import static org.junit.Assert.*;

public class OHubVersionEntryTest {
    @Test
    public void matchesEnabledRangesOnly() {
        OHubVersionEntry entry = new OHubVersionEntry("id", "Custom", "[3.5.0,3.6.0)",
                "https://example.com/metadata.json", false, true);

        assertTrue(entry.matches(Versions.parse("3.5.7")));
        assertFalse(entry.matches(Versions.parse("3.6.0")));

        OHubVersionEntry disabled = new OHubVersionEntry("id", "Custom", "[3.5.0,3.6.0)",
                "https://example.com/metadata.json", false, false);
        assertFalse(disabled.matches(Versions.parse("3.5.7")));
    }

    @Test
    public void resolvesOfficialFileAgainstBaseUrl() {
        OHubVersionEntry official = new OHubVersionEntry("id", "Official", "3.1.0",
                "metadata_config_3_1_0.json", true, true);
        OHubVersionEntry custom = new OHubVersionEntry("id", "Custom", "3.1.0",
                "https://example.com/metadata.json", false, true);

        assertEquals("https://example.com/base/metadata_config_3_1_0.json",
                official.resolveLocation("https://example.com/base/"));
        assertEquals("https://example.com/metadata.json",
                custom.resolveLocation("https://example.com/base/"));
    }

    @Test
    public void validatesNameRangeAndMetadata() {
        assertNotNull(OHubVersionEntry.validateNameAndRange("", "[3.5.0,3.6.0)"));
        assertNotNull(OHubVersionEntry.validateNameAndRange("Name", "3.5.0"));
        assertNull(OHubVersionEntry.validateNameAndRange("Name", "[3.5.0,3.6.0)"));

        assertNotNull(OHubVersionEntry.validateUser("Name", "[3.5.0,3.6.0)", ""));
        assertNull(OHubVersionEntry.validateUser("Name", "[3.5.0,3.6.0)",
                "https://example.com/metadata.json"));
    }

    @Test
    public void rejectsReversedVersionRange() {
        assertNotNull(OHubVersionEntry.validateNameAndRange("Name", "[3.6.0,3.5.0)"));
        assertNotNull(OHubVersionEntry.validateNameAndRange("Name", "[3.5.0,3.5.0)"));
    }

    @Test
    public void equalEntriesHaveValueSemantics() {
        OHubVersionEntry first = new OHubVersionEntry("id", "Custom", "[3.5.0,3.6.0)",
                "https://example.com/metadata.json", false, true);
        OHubVersionEntry second = new OHubVersionEntry("id", "Custom", "[3.5.0,3.6.0)",
                "https://example.com/metadata.json", false, true);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }
}
