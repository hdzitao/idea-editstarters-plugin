package io.github.hdzitao.editstarters.ohub;

import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;

import java.io.IOException;

/**
 * metadata 读取：location 可以是完整 HTTP(S) URL 或本地文件路径。
 *
 * @version 5.0.0
 */
public interface OHubRepository {
    OHubBootVersion loadMap(String location) throws IOException;

    MetadataConfig loadConfig(String location) throws IOException;
}
