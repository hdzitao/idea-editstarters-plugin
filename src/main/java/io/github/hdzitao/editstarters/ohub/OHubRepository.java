package io.github.hdzitao.editstarters.ohub;

import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;

import java.io.IOException;

/**
 * 旧版本 metadata 读取
 *
 * @version 5.0.0
 */
public interface OHubRepository {
    OHubBootVersion loadMap(OHubSource source) throws IOException;

    MetadataConfig loadConfig(OHubSource source, String fileName) throws IOException;
}
