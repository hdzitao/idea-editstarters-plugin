package io.github.hdzitao.editstarters.ohub;

import org.junit.Test;

import java.nio.file.Path;
import java.nio.file.Paths;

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
}
