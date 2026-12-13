package io.github.hdzitao.editstarters.ohub;

import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import io.github.hdzitao.editstarters.ohub.metadata.OHubMetaData;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.startspringio.MetadataMapper;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 校验仓库里的 bootVersion 数据能被插件映射成可用的 starter。
 */
public class BootVersionDataTest {
    private static final List<String> VERSIONS = List.of(
            "1.5.0", "2.0.0", "2.3.0", "2.6.0",
            "3.1.0", "3.2.0", "3.3.0", "3.4.0", "3.5.0",
            "4.0.0", "4.1.0", "4.2.0");

    @Test
    public void repositoryDataMapsToStarters() throws Exception {
        Path dataDir = Path.of("..", "bootVersion").toAbsolutePath().normalize();
        OHubSource source = new OHubSource("local", "Local", dataDir.toString(), true);
        DefaultOHubRepository repository = new DefaultOHubRepository();
        OHubBootVersion map = repository.loadMap(source);

        for (String version : VERSIONS) {
            OHubMetaData match = map.match(Versions.parse(version));
            assertNotNull("no metadata mapping for " + version, match);

            MetadataConfig config = repository.loadConfig(source, match.getMetadataConfig());
            SpringBoot springBoot = new MetadataMapper(Versions.parse(version)).map(config);

            assertFalse("no modules for " + version, springBoot.getModules().isEmpty());
            long starters = springBoot.getModules().stream()
                    .flatMap(module -> module.getValues().stream())
                    .count();
            assertTrue("too few starters for " + version + ": " + starters, starters > 20);
        }
    }
}
