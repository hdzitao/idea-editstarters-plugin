package io.github.hdzitao.editstarters.metadata;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MetadataVerifierTest {
    private static final String CONFIG_JSON = "{\"dependencies\":{\"content\":[]}}\n";

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private final MetadataStore store = new MetadataStore();
    private final MetadataVerifier verifier = new MetadataVerifier();

    @Test
    public void verifiesValidMetadata() throws Exception {
        Path dir = folder.getRoot().toPath();
        Path config = store.writeJson(dir, "metadata_config_3_5_0.json", CONFIG_JSON);

        MetadataMap map = store.readMap(dir);
        map.upsert("[3.5.0,3.6.0)", config.getFileName().toString(), MetadataStore.sha256(config));
        store.writeMap(dir, map);

        assertTrue(verifier.verify(dir).isEmpty());
    }

    @Test
    public void reportsMissingOrCorruptFiles() throws Exception {
        Path dir = folder.getRoot().toPath();
        Path config = dir.resolve("metadata_config_3_5_0.json");
        Files.write(config, "not json".getBytes(StandardCharsets.UTF_8));

        MetadataMap map = store.readMap(dir);
        map.upsert("[3.5.0,3.6.0)", config.getFileName().toString(), "wrong");
        store.writeMap(dir, map);

        List<String> errors = verifier.verify(dir);
        assertTrue(errors.stream().anyMatch(error -> error.contains("invalid JSON")));
        assertTrue(errors.stream().anyMatch(error -> error.contains("sha256 mismatch")));

        Files.delete(config);
        errors = verifier.verify(dir);
        assertTrue(errors.stream().anyMatch(error -> error.contains("file not found")));
    }

    @Test
    public void rejectsSingleVersionRanges() throws Exception {
        Path dir = folder.getRoot().toPath();
        Path config = store.writeJson(dir, "metadata_config_3_5_0.json", CONFIG_JSON);

        MetadataMap map = store.readMap(dir);
        addEntry(map, "3.5.0", config.getFileName().toString(), MetadataStore.sha256(config));
        store.writeMap(dir, map);

        assertTrue(verifier.verify(dir).stream()
                .anyMatch(error -> error.contains("single-version range")));
    }

    @Test
    public void detectsOverlappingRanges() throws Exception {
        Path dir = folder.getRoot().toPath();
        Path config = store.writeJson(dir, "metadata_config_3_5_0.json", CONFIG_JSON);

        MetadataMap map = store.readMap(dir);
        addEntry(map, "[3.4.0,3.6.0)", config.getFileName().toString(), MetadataStore.sha256(config));
        addEntry(map, "[3.5.0,3.6.0)", config.getFileName().toString(), MetadataStore.sha256(config));
        store.writeMap(dir, map);

        assertTrue(verifier.verify(dir).stream()
                .anyMatch(error -> error.startsWith("overlapping ranges")));
    }

    @Test
    public void countsDependenciesApplicableToVersion() {
        String json = "{\n"
                + "  \"dependencies\": {\n"
                + "    \"content\": [\n"
                + "      {\n"
                + "        \"name\": \"Web\",\n"
                + "        \"content\": [\n"
                + "          {\"compatibilityRange\": \"[3.0.0,3.3.0)\"},\n"
                + "          {\"compatibilityRange\": \"[3.3.0,4.0.0)\"},\n"
                + "          {}\n"
                + "        ]\n"
                + "      }\n"
                + "    ]\n"
                + "  }\n"
                + "}";

        assertEquals(2, MetadataVerifier.applicableCount(json, "3.3.0"));
        assertEquals(2, MetadataVerifier.applicableCount(json, "3.1.0"));
        assertEquals(0, MetadataVerifier.applicableCount("{}", "3.3.0"));
    }

    private static void addEntry(MetadataMap map, String range, String file, String sha) {
        MetadataMap.Entry entry = new MetadataMap.Entry();
        entry.setVersionRange(range);
        entry.setMetadataConfig(file);
        entry.setEnable(true);
        entry.setSha256(sha);
        map.getMetaDataList().add(entry);
    }
}
