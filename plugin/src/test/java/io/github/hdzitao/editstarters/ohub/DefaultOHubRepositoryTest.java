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

import static org.junit.Assert.*;

public class DefaultOHubRepositoryTest {
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void loadsMapAndConfigFromLocalFiles() throws Exception {
        Path dir = folder.getRoot().toPath();
        Files.write(dir.resolve("metadata_map.json"), ("{\n"
                + "  \"masterEnable\": true,\n"
                + "  \"metaDataList\": [\n"
                + "    {\"versionRange\": \"3.1.0\", \"metadataConfig\": \"metadata_config_3_1_0.json\", \"enable\": true}\n"
                + "  ]\n"
                + "}").getBytes(StandardCharsets.UTF_8));
        Files.write(dir.resolve("metadata_config_3_1_0.json"), ("{\n"
                + "  \"dependencies\": {\n"
                + "    \"content\": [\n"
                + "      {\n"
                + "        \"name\": \"Web\",\n"
                + "        \"content\": [\n"
                + "          {\"id\": \"web\", \"name\": \"Spring Web\", \"groupId\": \"org.springframework.boot\",\n"
                + "           \"artifactId\": \"spring-boot-starter-web\"}\n"
                + "        ]\n"
                + "      }\n"
                + "    ]\n"
                + "  }\n"
                + "}").getBytes(StandardCharsets.UTF_8));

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
        Files.write(map, "{\"masterEnable\": true, \"metaDataList\": []}".getBytes(StandardCharsets.UTF_8));

        OHubBootVersion result = new DefaultOHubRepository().loadMap(map.toUri().toString());

        assertEquals(0, result.getMetaDataList().size());
    }
}
