package io.github.hdzitao.editstarters.ohub;

import org.junit.Test;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

public class OHubSourceTest {
    @Test
    public void joinsRemoteMapUrlWithoutDoubleSlash() {
        OHubSource source = new OHubSource("id", "Test", "https://example.com/base/", true);

        assertEquals("https://example.com/base/metadata_map.json", source.metadataMapLocation());
        assertEquals("https://example.com/base/metadata_config_3_1_0.json",
                source.metadataLocation("metadata_config_3_1_0.json"));
    }

    @Test
    public void joinsLocalPath() {
        Path base = Paths.get("build/tmp/ohub-test").toAbsolutePath().normalize();
        OHubSource source = new OHubSource("id", "Local", base.toString(), true);

        assertFalse(source.isRemote());
        assertEquals(base.resolve("metadata_map.json").toString(), source.metadataMapLocation());
        assertEquals(base.resolve("metadata_config_3_1_0.json").toString(),
                source.metadataLocation("metadata_config_3_1_0.json"));
    }

    @Test
    public void rejectsTraversalAndAbsoluteFileNames() {
        OHubSource source = new OHubSource("id", "Test", "https://example.com/base", true);

        assertThrows(IllegalArgumentException.class, () -> source.metadataLocation("../secret.json"));
        assertThrows(IllegalArgumentException.class, () -> source.metadataLocation("/etc/passwd"));
        assertThrows(IllegalArgumentException.class, () -> source.metadataLocation("a/b.json"));
        assertThrows(IllegalArgumentException.class, () -> source.metadataLocation(""));
        assertThrows(IllegalArgumentException.class, () -> source.metadataLocation(null));
    }

    @Test
    public void validatesLocations() {
        assertNull(OHubSource.validateLocation("https://example.com/base"));
        assertNull(OHubSource.validateLocation("http://internal.example.com/metadata"));
        assertNull(OHubSource.validateLocation(Paths.get("build").toAbsolutePath().toString()));
        assertNull(OHubSource.validateLocation(Paths.get("build").toAbsolutePath().toUri().toString()));

        assertNotNull(OHubSource.validateLocation(""));
        assertNotNull(OHubSource.validateLocation("relative/path"));
        assertNotNull(OHubSource.validateLocation("ftp://example.com"));
    }

    @Test
    public void selectionKeyIncludesIdAndLocation() {
        OHubSource source = new OHubSource("github", "GitHub", "https://example.com/base", true);

        assertEquals("github@https://example.com/base", source.selectionKey());
    }

    @Test
    public void matchesFirstEnabledSavedVersion() {
        OHubSource source = new OHubSource("id", "Test", "https://example.com", true,
                List.of(new OHubVersion("[3.0.0,3.5.0)", "old.json", false),
                        new OHubVersion("[3.0.0,4.0.0)", "match.json", true),
                        new OHubVersion("[4.0.0,5.0.0)", "newer.json", true)),
                true, 1L);

        assertEquals("match.json",
                source.match(io.github.hdzitao.editstarters.version.Versions.parse("3.5.0")).metadataConfig());
    }

    @Test
    public void returnsNullWhenMasterDisabled() {
        OHubSource source = new OHubSource("id", "Test", "https://example.com", true,
                List.of(new OHubVersion("[3.0.0,4.0.0)", "match.json", true)), false, 1L);

        assertNull(source.match(io.github.hdzitao.editstarters.version.Versions.parse("3.5.0")));
    }
}
