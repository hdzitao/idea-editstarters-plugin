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

public class IndexerTest {
    private static final String CONFIG_JSON = "{\"dependencies\":{\"content\":[]}}\n";

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void derivesLineRangeAndFileName() {
        assertEquals("[3.5.0,3.6.0)", Indexer.lineRange("3.5.0"));
        assertEquals("metadata_config_3_5_0.json", Indexer.fileName("3.5"));
    }

    @Test
    public void picksOnlyStableBootLines() {
        String json = """
                {
                  "bootVersions": {
                    "content": [
                      {"id": "4.2.0"},
                      {"id": "4.1.3"},
                      {"id": "4.2.1-SNAPSHOT"},
                      {"id": "4.0.0-RC1"}
                    ]
                  }
                }
                """;

        assertEquals(List.of("4.2", "4.1"), Indexer.stableLines(json));
    }

    @Test
    public void countsDependenciesApplicableToVersion() {
        String json = """
                {
                  "dependencies": {
                    "content": [
                      {
                        "name": "Web",
                        "content": [
                          {"compatibilityRange": "[3.0.0,3.3.0)"},
                          {"compatibilityRange": "[3.3.0,4.0.0)"},
                          {}
                        ]
                      }
                    ]
                  }
                }
                """;

        assertEquals(2, Indexer.countApplicable(json, "3.3.0"));
        assertEquals(2, Indexer.countApplicable(json, "3.1.0"));
    }

    @Test
    public void verifiesValidMetadata() throws Exception {
        Path dir = folder.getRoot().toPath();
        Path config = dir.resolve("metadata_config_3_5_0.json");
        Files.writeString(config, CONFIG_JSON, StandardCharsets.UTF_8);

        MetadataMap map = new MetadataMap();
        map.upsert("[3.5.0,3.6.0)", config.getFileName().toString(), Indexer.sha256(config));
        map.write(dir.resolve("metadata_map.json"));

        assertTrue(new Indexer().verify(dir).isEmpty());
    }

    @Test
    public void reportsMissingOrCorruptFiles() throws Exception {
        Path dir = folder.getRoot().toPath();
        Path config = dir.resolve("metadata_config_3_5_0.json");
        Files.writeString(config, "not json", StandardCharsets.UTF_8);

        MetadataMap map = new MetadataMap();
        map.upsert("[3.5.0,3.6.0)", config.getFileName().toString(), "wrong");
        map.write(dir.resolve("metadata_map.json"));

        List<String> errors = new Indexer().verify(dir);
        assertTrue(errors.stream().anyMatch(error -> error.contains("invalid JSON")));
        assertTrue(errors.stream().anyMatch(error -> error.contains("sha256 mismatch")));

        Files.delete(config);
        errors = new Indexer().verify(dir);
        assertTrue(errors.stream().anyMatch(error -> error.contains("file not found")));
    }

    @Test
    public void detectsOverlappingRanges() throws Exception {
        Path dir = folder.getRoot().toPath();
        Path config = dir.resolve("metadata_config_3_5_0.json");
        Files.writeString(config, CONFIG_JSON, StandardCharsets.UTF_8);

        MetadataMap map = new MetadataMap();
        addEntry(map, "[3.4.0,3.6.0)", config.getFileName().toString(), Indexer.sha256(config));
        addEntry(map, "[3.5.0,3.6.0)", config.getFileName().toString(), Indexer.sha256(config));
        map.write(dir.resolve("metadata_map.json"));

        List<String> errors = new Indexer().verify(dir);
        assertTrue(errors.stream().anyMatch(error -> error.startsWith("overlapping ranges")));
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
