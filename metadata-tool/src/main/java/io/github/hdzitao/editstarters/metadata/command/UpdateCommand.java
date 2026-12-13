package io.github.hdzitao.editstarters.metadata.command;

import io.github.hdzitao.editstarters.metadata.MetadataMap;
import io.github.hdzitao.editstarters.metadata.MetadataStore;
import io.github.hdzitao.editstarters.metadata.StartSpringIoClient;
import io.github.hdzitao.editstarters.metadata.VersionRanges;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 抓取 start.spring.io 当前 metadata 并更新索引。
 *
 * @version 5.0.0
 */
public final class UpdateCommand {
    private final StartSpringIoClient client;
    private final MetadataStore store;

    public UpdateCommand(StartSpringIoClient client, MetadataStore store) {
        this.client = client;
        this.store = store;
    }

    public void run(Path dataDir) throws IOException {
        Files.createDirectories(dataDir);

        String json = client.fetchConfig();
        List<String> lines = StartSpringIoClient.stableLines(json);
        if (lines.isEmpty()) {
            throw new IOException("No stable Spring Boot versions found");
        }

        String fileName = VersionRanges.fileName(lines.get(0) + ".0");
        Path file = store.writeJson(dataDir, fileName, json);
        String sha256 = MetadataStore.sha256(file);

        MetadataMap map = store.readMap(dataDir);
        for (String line : lines) {
            map.upsert(VersionRanges.lineRange(line + ".0"), fileName, sha256);
        }
        // 同一个文件可能被多个 range 引用，全部更新 sha256
        for (MetadataMap.Entry entry : map.getMetaDataList()) {
            if (fileName.equals(entry.getMetadataConfig())) {
                entry.setSha256(sha256);
            }
        }
        store.writeMap(dataDir, map);
    }
}
