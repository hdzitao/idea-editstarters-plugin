package io.github.hdzitao.editstarters.ohub;

import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class DefaultOHubRepositoryTest {
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void loadsMapAndConfigFromLocalFiles() throws Exception {
        Path dir = folder.getRoot().toPath();
        Files.writeString(dir.resolve("metadata_map.json"), """
                {
                  "masterEnable": true,
                  "metaDataList": [
                    {"versionRange": "3.1.0", "metadataConfig": "metadata_config_3_1_0.json", "enable": true}
                  ]
                }
                """, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("metadata_config_3_1_0.json"), """
                {
                  "dependencies": {
                    "content": [
                      {
                        "name": "Web",
                        "content": [
                          {"id": "web", "name": "Spring Web", "groupId": "org.springframework.boot",
                           "artifactId": "spring-boot-starter-web"}
                        ]
                      }
                    ]
                  }
                }
                """, StandardCharsets.UTF_8);

        DefaultOHubRepository repository = new DefaultOHubRepository();
        OHubBootVersion map = repository.loadMap(dir.resolve("metadata_map.json").toString());
        assertNotNull(map);
        assertNotNull(map.match(Versions.parse("3.1.5")));

        MetadataConfig config = repository.loadConfig(dir.resolve("metadata_config_3_1_0.json").toString());
        assertNotNull(config);
        assertTrue(config.getDependencies().getContent().size() > 0);
    }

    @Test
    public void loadsFromFileUri() throws Exception {
        Path map = folder.newFile("metadata_map.json").toPath();
        Files.writeString(map, """
                {"masterEnable": true, "metaDataList": []}
                """, StandardCharsets.UTF_8);

        OHubBootVersion result = new DefaultOHubRepository().loadMap(map.toUri().toString());

        assertEquals(0, result.getMetaDataList().size());
    }
}
