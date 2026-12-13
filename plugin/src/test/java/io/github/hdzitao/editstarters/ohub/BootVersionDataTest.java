package io.github.hdzitao.editstarters.ohub;

import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import io.github.hdzitao.editstarters.ohub.metadata.OHubMetaData;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.startspringio.MetadataMapper;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 校验仓库里的 bootVersion 数据：每条版本线都命中正确的文件，并能映射出 starter。
 */
public class BootVersionDataTest {
    @Test
    public void repositoryDataMapsToStarters() throws Exception {
        Path dataDir = Path.of("..", "bootVersion").toAbsolutePath().normalize();
        OHubSource source = new OHubSource("local", "Local", dataDir.toString(), true);
        DefaultOHubRepository repository = new DefaultOHubRepository();
        OHubBootVersion map = repository.loadMap(source);

        for (Map.Entry<String, String> expected : expectedFiles().entrySet()) {
            String version = expected.getKey();
            OHubMetaData match = map.match(Versions.parse(version));
            assertNotNull("no metadata mapping for " + version, match);
            assertEquals("wrong metadata file for " + version,
                    expected.getValue(), match.getMetadataConfig());

            MetadataConfig config = repository.loadConfig(source, match.getMetadataConfig());
            SpringBoot springBoot = new MetadataMapper(Versions.parse(version)).map(config);

            assertFalse("no modules for " + version, springBoot.getModules().isEmpty());
            long starters = springBoot.getModules().stream()
                    .flatMap(module -> module.getValues().stream())
                    .count();
            assertTrue("too few starters for " + version + ": " + starters, starters > 20);
        }
    }

    private static Map<String, String> expectedFiles() {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("1.5.5", "metadata_config_1_5_0.json");
        expected.put("2.0.5", "metadata_config_2_0_0.json");
        expected.put("2.1.0", "metadata_config_2_0_0.json");
        expected.put("2.2.0", "metadata_config_2_2_0.json");
        expected.put("2.2.2", "metadata_config_2_2_2.json");
        expected.put("2.3.0", "metadata_config_2_3_0.json");
        expected.put("2.5.0", "metadata_config_2_3_0.json");
        expected.put("2.6.0", "metadata_config_2_6_0.json");
        expected.put("3.0.0", "metadata_config_2_6_0.json");
        expected.put("3.1.0", "metadata_config_3_1_0.json");
        expected.put("3.1.5", "metadata_config_3_1_0.json");
        expected.put("3.2.0", "metadata_config_3_2_0.json");
        expected.put("3.3.0", "metadata_config_3_3_0.json");
        expected.put("3.4.0", "metadata_config_3_4_0.json");
        expected.put("3.5.0", "metadata_config_3_5_0.json");
        expected.put("4.0.0", "metadata_config_4_2_0.json");
        expected.put("4.1.0", "metadata_config_4_2_0.json");
        expected.put("4.2.0", "metadata_config_4_2_0.json");
        return expected;
    }
}
