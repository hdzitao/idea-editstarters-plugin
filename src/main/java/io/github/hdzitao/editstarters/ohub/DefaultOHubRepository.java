package io.github.hdzitao.editstarters.ohub;

import io.github.hdzitao.editstarters.http.JsonHttp;
import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 按 source 类型分派：HTTP 或本地目录
 *
 * @version 5.0.0
 */
public final class DefaultOHubRepository implements OHubRepository {
    @Override
    public OHubBootVersion loadMap(OHubSource source) throws IOException {
        return load(source, source.metadataMapLocation(), OHubBootVersion.class);
    }

    @Override
    public MetadataConfig loadConfig(OHubSource source, String fileName) throws IOException {
        return load(source, source.metadataLocation(fileName), MetadataConfig.class);
    }

    @Override
    public MetadataConfig loadConfigDirect(String location) throws IOException {
        if (location.startsWith("http://") || location.startsWith("https://")) {
            return JsonHttp.get(location, MetadataConfig.class);
        }
        return JsonHttp.fromJson(Files.readString(OHubSource.toPath(location), StandardCharsets.UTF_8),
                MetadataConfig.class);
    }

    private <T> T load(OHubSource source, String location, Class<T> type) throws IOException {
        if (source.isRemote()) {
            return JsonHttp.get(location, type);
        }

        Path path = OHubSource.toPath(location);
        return JsonHttp.fromJson(Files.readString(path, StandardCharsets.UTF_8), type);
    }
}
