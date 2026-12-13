package io.github.hdzitao.editstarters.metadata;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.hdzitao.editstarters.version.Version;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * metadata 数据目录校验。
 *
 * @version 5.0.0
 */
public final class MetadataVerifier {
    private final MetadataStore store = new MetadataStore();

    public List<String> verify(Path dataDir) throws IOException {
        List<String> errors = new ArrayList<>();
        Path mapFile = dataDir.resolve(MetadataStore.MAP_FILE);
        if (!Files.isRegularFile(mapFile)) {
            errors.add(MetadataStore.MAP_FILE + " not found in " + dataDir);
            return errors;
        }

        MetadataMap map = store.readMap(dataDir);
        List<MetadataMap.Entry> active = new ArrayList<>();
        for (MetadataMap.Entry entry : map.getMetaDataList()) {
            if (!entry.isEnable()) {
                continue;
            }
            if (entry.getVersionRange() == null || entry.getVersionRange().trim().isEmpty()) {
                errors.add(entry.getMetadataConfig() + ": empty versionRange");
                continue;
            }
            if (entry.getMetadataConfig() == null || entry.getMetadataConfig().trim().isEmpty()) {
                errors.add(entry.getVersionRange() + ": empty metadataConfig");
                continue;
            }
            verifyRange(entry, errors);
            verifyFile(dataDir, entry, errors);
            active.add(entry);
        }

        verifyNoOverlaps(active, errors);
        return errors;
    }

    private void verifyRange(MetadataMap.Entry entry, List<String> errors) {
        if (VersionRanges.parseRange(entry.getVersionRange()) == null) {
            errors.add(entry.getVersionRange() + ": invalid version range");
            return;
        }

        String range = entry.getVersionRange().trim();
        if (!range.startsWith("[") && !range.startsWith("(")) {
            errors.add(range + ": single-version range is unbounded in the plugin; "
                    + "use [x.y.0,x.(y+1).0)");
        }
    }

    private void verifyFile(Path dataDir, MetadataMap.Entry entry, List<String> errors) throws IOException {
        Path file = dataDir.resolve(entry.getMetadataConfig());
        if (!Files.isRegularFile(file)) {
            errors.add(entry.getMetadataConfig() + ": file not found");
            return;
        }

        try {
            if (!hasDependenciesContent(store.readText(file))) {
                errors.add(entry.getMetadataConfig() + ": missing dependencies.content");
            }
        } catch (Exception e) {
            errors.add(entry.getMetadataConfig() + ": invalid JSON (" + e.getMessage() + ")");
        }

        if (entry.getSha256() != null && !entry.getSha256().trim().isEmpty()
                && !entry.getSha256().equals(MetadataStore.sha256(file))) {
            errors.add(entry.getMetadataConfig() + ": sha256 mismatch");
        }
    }

    private static void verifyNoOverlaps(List<MetadataMap.Entry> entries, List<String> errors) {
        for (int i = 0; i < entries.size(); i++) {
            for (int j = i + 1; j < entries.size(); j++) {
                VersionRanges.VersionRange first = VersionRanges.parseRange(entries.get(i).getVersionRange());
                VersionRanges.VersionRange second = VersionRanges.parseRange(entries.get(j).getVersionRange());
                if (first != null && second != null && first.overlaps(second)) {
                    errors.add("overlapping ranges: " + entries.get(i).getVersionRange()
                            + " and " + entries.get(j).getVersionRange());
                }
            }
        }
    }

    private static boolean hasDependenciesContent(String json) {
        JsonElement root = JsonParser.parseString(json);
        if (!root.isJsonObject() || !root.getAsJsonObject().has("dependencies")) {
            return false;
        }
        JsonObject dependencies = root.getAsJsonObject().getAsJsonObject("dependencies");
        return dependencies.has("content") && dependencies.get("content").isJsonArray();
    }

    /**
     * 统计与目标版本匹配的依赖数量，防止回填了错误的 YAML 快照
     */
    public static int applicableCount(String json, String version) {
        Version target = VersionRanges.parse(version);
        if (target == null) {
            return 0;
        }

        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        JsonObject dependencies = root.getAsJsonObject("dependencies");
        if (dependencies == null || !dependencies.has("content")) {
            return 0;
        }

        int count = 0;
        JsonArray modules = dependencies.getAsJsonArray("content");
        for (JsonElement module : modules) {
            if (!module.isJsonObject() || !module.getAsJsonObject().has("content")) {
                continue;
            }
            for (JsonElement dependency : module.getAsJsonObject().getAsJsonArray("content")) {
                if (!dependency.isJsonObject()) {
                    continue;
                }
                JsonObject object = dependency.getAsJsonObject();
                String range = object.has("compatibilityRange")
                        ? object.get("compatibilityRange").getAsString() : null;
                if (range == null || range.trim().isEmpty()) {
                    count++;
                    continue;
                }
                VersionRanges.VersionRange parsed = VersionRanges.parseRange(range);
                if (parsed != null && parsed.contains(target)) {
                    count++;
                }
            }
        }
        return count;
    }
}
