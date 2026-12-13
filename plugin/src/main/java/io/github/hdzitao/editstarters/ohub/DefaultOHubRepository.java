package io.github.hdzitao.editstarters.ohub;

import io.github.hdzitao.editstarters.http.JsonHttp;
import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * 按 location 类型读取 HTTP 或本地文件。
 *
 * @version 5.0.0
 */
public final class DefaultOHubRepository implements OHubRepository {
    @Override
    public OHubBootVersion loadMap(String location) throws IOException {
        return load(location, OHubBootVersion.class);
    }

    @Override
    public MetadataConfig loadConfig(String location) throws IOException {
        return load(location, MetadataConfig.class);
    }

    private <T> T load(String location, Class<T> type) throws IOException {
        if (location.startsWith("http://") || location.startsWith("https://")) {
            return JsonHttp.get(location, type);
        }
        return JsonHttp.fromJson(new String(Files.readAllBytes(OHubVersionEntry.toPath(location)),
                StandardCharsets.UTF_8), type);
    }
}
