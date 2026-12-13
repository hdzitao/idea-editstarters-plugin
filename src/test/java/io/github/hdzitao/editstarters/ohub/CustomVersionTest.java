package io.github.hdzitao.editstarters.ohub;

import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class CustomVersionTest {
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void matchesVersionRange() {
        CustomVersion version = new CustomVersion("id", "My Boot", "[3.5.0,3.6.0)",
                "https://example.com/metadata.json", true);

        assertTrue(version.matches(Versions.parse("3.5.7")));
        assertFalse(version.matches(Versions.parse("3.6.0")));
        assertFalse(new CustomVersion("id", "My Boot", "[3.5.0,3.6.0)",
                "https://example.com/metadata.json", false).matches(Versions.parse("3.5.7")));
    }

    @Test
    public void validatesInputs() {
        assertNotNull(CustomVersion.validate("", "[3.5.0,3.6.0)", "https://example.com/metadata.json"));
        assertNotNull(CustomVersion.validate("Name", "3.5.0", "https://example.com/metadata.json"));
        assertNotNull(CustomVersion.validate("Name", "[3.5.0,3.6.0)", ""));
        assertNull(CustomVersion.validate("Name", "[3.5.0,3.6.0)", "https://example.com/metadata.json"));
    }

    @Test
    public void validatesExistingLocalFile() throws Exception {
        Path file = folder.newFile("metadata.json").toPath();

        assertNull(CustomVersion.validate("Name", "[3.5.0,3.6.0)", file.toString()));
    }
}
