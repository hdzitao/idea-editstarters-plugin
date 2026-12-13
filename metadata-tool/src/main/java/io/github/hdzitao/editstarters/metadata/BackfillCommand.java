package io.github.hdzitao.editstarters.metadata;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 从 start.spring.io 历史 application.yml 回填一条版本线。
 *
 * @version 5.0.0
 */
public final class BackfillCommand {
    private final MetadataStore store;
    private final HttpFetcher fetcher;

    public BackfillCommand(MetadataStore store) {
        this(store, new HttpFetcher());
    }

    BackfillCommand(MetadataStore store, HttpFetcher fetcher) {
        this.store = store;
        this.fetcher = fetcher;
    }

    public void run(Path dataDir, String version, String yamlLocation) throws IOException {
        Files.createDirectories(dataDir);

        String yaml = readYaml(yamlLocation);
        String json = YamlConverter.convert(yaml);
        if (MetadataVerifier.applicableCount(json, version) == 0) {
            throw new IOException("No dependencies in the YAML apply to Spring Boot " + version);
        }

        String fileName = VersionRanges.fileName(version);
        Path file = store.writeJson(dataDir, fileName, json);

        MetadataMap map = store.readMap(dataDir);
        map.upsert(VersionRanges.lineRange(version), fileName, MetadataStore.sha256(file));
        store.writeMap(dataDir, map);
    }

    private String readYaml(String location) throws IOException {
        if (location.startsWith("http://") || location.startsWith("https://")) {
            return fetcher.get(location);
        }
        return store.readText(Path.of(location));
    }
}
