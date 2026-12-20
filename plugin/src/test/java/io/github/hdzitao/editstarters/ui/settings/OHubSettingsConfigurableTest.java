package io.github.hdzitao.editstarters.ui.settings;

import io.github.hdzitao.editstarters.ohub.OHubVersionEntry;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.Assert.*;

public class OHubSettingsConfigurableTest {
    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void deletesOnlyUnreferencedManagedFilesWhenApplying() throws Exception {
        Path configDir = temp.newFolder("config").toPath();
        Path customDir = Files.createDirectories(configDir.resolve("editstarters/custom"));
        Path kept = Files.write(customDir.resolve("kept.json"), "{}".getBytes(StandardCharsets.UTF_8));
        Path removed = Files.write(customDir.resolve("removed.json"), "{}".getBytes(StandardCharsets.UTF_8));
        Set<Path> pending = new LinkedHashSet<>(Arrays.asList(kept, removed));

        OHubSettingsConfigurable.deleteUnreferencedFiles(configDir, pending,
                Collections.singletonList(customEntry(kept)));

        assertTrue(Files.exists(kept));
        assertFalse(Files.exists(removed));
    }

    @Test
    public void ignoresFilesOutsideManagedDirectory() throws Exception {
        Path configDir = temp.newFolder("config").toPath();
        Path outside = Files.write(temp.newFile("outside.json").toPath(), "{}".getBytes(StandardCharsets.UTF_8));

        assertNull(OHubSettingsConfigurable.managedCustomFile(configDir, customEntry(outside)));

        Path managed = Files.createDirectories(configDir.resolve("editstarters/custom")).resolve("managed.json");
        assertEquals(managed.toAbsolutePath().normalize(),
                OHubSettingsConfigurable.managedCustomFile(configDir, customEntry(managed)));
    }

    private static OHubVersionEntry customEntry(Path file) {
        return new OHubVersionEntry("id", "Custom", "[3.0.0,4.0.0)", file.toString(), false, true);
    }
}
