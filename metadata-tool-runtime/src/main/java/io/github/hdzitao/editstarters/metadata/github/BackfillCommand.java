package io.github.hdzitao.editstarters.metadata.github;

import io.github.hdzitao.editstarters.metadata.MetadataMap;
import io.github.hdzitao.editstarters.metadata.MetadataStore;
import io.github.hdzitao.editstarters.metadata.VersionRanges;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 自动定位并回填一条版本线。
 *
 * @version 5.0.0
 */
public final class BackfillCommand {
    private final MetadataStore store;
    private final MetadataDiscoverer discoverer;

    public BackfillCommand(MetadataStore store, MetadataDiscoverer discoverer) {
        this.store = store;
        this.discoverer = discoverer;
    }

    public void run(Path dataDir, String version) throws IOException {
        Files.createDirectories(dataDir);

        MetadataDiscoverer.DiscoveredMetadata discovered = discoverer.discover(version);
        String fileName = VersionRanges.fileName(version);
        Path file = store.writeJson(dataDir, fileName, discovered.json());

        MetadataMap map = store.readMap(dataDir);
        map.upsert(VersionRanges.lineRange(version), fileName, MetadataStore.sha256(file));
        store.writeMap(dataDir, map);

        System.out.println("Discovered " + discovered.commitSha() + " (" + discovered.commitDate()
                + "), " + discovered.applicableCount() + " applicable dependencies");
    }
}
