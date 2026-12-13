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

    /**
     * 直接读取一份 metadata JSON（本地文件或完整 URL），用于用户自定义版本。
     */
    default MetadataConfig loadConfigDirect(String location) throws IOException {
        throw new UnsupportedOperationException("Direct metadata loading is not supported");
    }
}
