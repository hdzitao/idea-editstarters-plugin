package io.github.hdzitao.editstarters.metadata;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * metadata 文件写入、索引生成和校验
 *
 * @version 5.0.0
 */
public final class Indexer {
    private static final String MAP_FILE = "metadata_map.json";

    /**
     * 抓取 start.spring.io 当前支持的版本线，写一份快照并更新索引
     */
    public void update(Path dataDir, String baseUrl) throws IOException {
        Files.createDirectories(dataDir);

        String json = new HttpFetcher().get(stripTrailingSlash(baseUrl) + "/metadata/config");
        List<String> lines = stableLines(json);
        if (lines.isEmpty()) {
            throw new IOException("No stable Spring Boot versions found in " + baseUrl);
        }

        String newest = lines.get(0);
        String fileName = fileName(newest + ".0");
        Path file = dataDir.resolve(fileName);
        writeIfChanged(file, pretty(json));

        String sha256 = sha256(file);
        MetadataMap map = MetadataMap.read(dataDir.resolve(MAP_FILE));
        for (String line : lines) {
            map.upsert(lineRange(line + ".0"), fileName, sha256);
        }
        map.write(dataDir.resolve(MAP_FILE));
    }

    /**
     * 从 start.spring.io 的历史 application.yml 回填一条版本线
     */
    public void backfill(Path dataDir, String version, String yaml) throws IOException {
        Files.createDirectories(dataDir);

        String json = YamlConverter.convert(yaml);
        int applicable = countApplicable(json, version);
        if (applicable == 0) {
            throw new IOException("No dependencies in the YAML apply to Spring Boot " + version);
        }

        String fileName = fileName(version);
        Path file = dataDir.resolve(fileName);
        writeIfChanged(file, pretty(json));

        MetadataMap map = MetadataMap.read(dataDir.resolve(MAP_FILE));
        map.upsert(lineRange(version), fileName, sha256(file));
        map.write(dataDir.resolve(MAP_FILE));
    }

    public List<String> verify(Path dataDir) throws IOException {
        List<String> errors = new ArrayList<>();
        Path mapFile = dataDir.resolve(MAP_FILE);
        if (!Files.isRegularFile(mapFile)) {
            errors.add(MAP_FILE + " not found in " + dataDir);
            return errors;
        }

        MetadataMap map = MetadataMap.read(mapFile);
        List<MetadataMap.Entry> active = new ArrayList<>();
        for (MetadataMap.Entry entry : map.getMetaDataList()) {
            if (!entry.isEnable()) {
                continue;
            }
            if (entry.getVersionRange() == null || entry.getVersionRange().isBlank()) {
                errors.add(entry.getMetadataConfig() + ": empty versionRange");
                continue;
            }
            if (entry.getMetadataConfig() == null || entry.getMetadataConfig().isBlank()) {
                errors.add(entry.getVersionRange() + ": empty metadataConfig");
                continue;
            }
            if (parseRange(entry.getVersionRange()) == null) {
                errors.add(entry.getVersionRange() + ": invalid version range");
            } else {
                String range = entry.getVersionRange().trim();
                if (!range.startsWith("[") && !range.startsWith("(")) {
                    errors.add(range + ": single-version range is unbounded in the plugin; "
                            + "use [x.y.0,x.(y+1).0)");
                }
            }

            Path file = dataDir.resolve(entry.getMetadataConfig());
            if (!Files.isRegularFile(file)) {
                errors.add(entry.getMetadataConfig() + ": file not found");
                continue;
            }

            try {
                JsonElement root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
                if (!root.isJsonObject()
                        || !root.getAsJsonObject().has("dependencies")
                        || !root.getAsJsonObject().getAsJsonObject("dependencies").has("content")) {
                    errors.add(entry.getMetadataConfig() + ": missing dependencies.content");
                }
            } catch (Exception e) {
                errors.add(entry.getMetadataConfig() + ": invalid JSON (" + e.getMessage() + ")");
            }

            if (entry.getSha256() != null && !entry.getSha256().isBlank()
                    && !entry.getSha256().equals(sha256(file))) {
                errors.add(entry.getMetadataConfig() + ": sha256 mismatch");
            }
            active.add(entry);
        }

        for (int i = 0; i < active.size(); i++) {
            for (int j = i + 1; j < active.size(); j++) {
                VersionRange first = parseRange(active.get(i).getVersionRange());
                VersionRange second = parseRange(active.get(j).getVersionRange());
                if (first != null && second != null && first.overlaps(second)) {
                    errors.add("overlapping ranges: " + active.get(i).getVersionRange()
                            + " and " + active.get(j).getVersionRange());
                }
            }
        }
        return errors;
    }

    /**
     * 当前稳定版本线（major.minor），按版本倒序
     */
    static List<String> stableLines(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        JsonObject bootVersions = root.getAsJsonObject("bootVersions");
        if (bootVersions == null || !bootVersions.has("content")) {
            return List.of();
        }

        Set<String> lines = new TreeSet<>();
        JsonArray content = bootVersions.getAsJsonArray("content");
        for (JsonElement element : content) {
            if (!element.isJsonObject()) {
                continue;
            }
            String id = element.getAsJsonObject().has("id")
                    ? element.getAsJsonObject().get("id").getAsString() : "";
            if (id.isEmpty() || !id.matches("\\d+\\.\\d+\\.\\d+")) {
                continue;
            }
            int[] version = parseVersion(id);
            if (version != null) {
                lines.add(version[0] + "." + version[1]);
            }
        }
        List<String> result = new ArrayList<>(lines);
        result.sort((first, second) -> compare(parseVersion(second + ".0"), parseVersion(first + ".0")));
        return result;
    }

    static String fileName(String version) {
        int[] numbers = requireVersion(version);
        return "metadata_config_" + numbers[0] + "_" + numbers[1] + "_0.json";
    }

    static String lineRange(String version) {
        int[] numbers = requireVersion(version);
        return "[" + numbers[0] + "." + numbers[1] + ".0,"
                + numbers[0] + "." + (numbers[1] + 1) + ".0)";
    }

    static String sha256(Path file) throws IOException {
        try (InputStream input = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) >= 0) {
                digest.update(buffer, 0, read);
            }
            StringBuilder result = new StringBuilder();
            for (byte b : digest.digest()) {
                result.append(String.format("%02x", b));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static void writeIfChanged(Path file, String content) throws IOException {
        if (Files.isRegularFile(file)
                && Files.readString(file, StandardCharsets.UTF_8).equals(content)) {
            return;
        }
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    static String pretty(String json) {
        return MetadataMap.gson().toJson(JsonParser.parseString(json)) + "\n";
    }

    /**
     * 统计与目标版本匹配的依赖数量，防止回填了错误的 YAML 快照
     */
    static int countApplicable(String json, String version) {
        int[] target = parseVersion(version);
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
                if (range == null || range.isBlank()) {
                    count++;
                    continue;
                }
                VersionRange parsed = parseRange(range);
                if (parsed != null && parsed.contains(target)) {
                    count++;
                }
            }
        }
        return count;
    }

    static VersionRange parseRange(String range) {
        String value = range == null ? "" : range.trim();
        if (value.isEmpty()) {
            return null;
        }

        char first = value.charAt(0);
        if (first == '[' || first == '(') {
            char last = value.charAt(value.length() - 1);
            if (last != ']' && last != ')') {
                return null;
            }
            String[] parts = value.substring(1, value.length() - 1).split(",", -1);
            if (parts.length != 2) {
                return null;
            }
            int[] low = parseVersion(parts[0]);
            int[] high = parseVersion(parts[1]);
            if (low == null || high == null) {
                return null;
            }
            return new VersionRange(low, high, first == '[', last == ']');
        }

        int[] version = parseVersion(value);
        return version == null ? null : new VersionRange(version, version, true, true);
    }

    static int[] parseVersion(String text) {
        String value = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        if (value.isEmpty()) {
            return null;
        }

        String[] parts = value.split("\\.");
        int[] result = new int[3];
        for (int i = 0; i < parts.length && i < 3; i++) {
            String part = parts[i].replaceAll("[^0-9x]", "");
            if (part.equals("x")) {
                result[i] = 999;
            } else if (part.isEmpty()) {
                result[i] = 0;
            } else {
                try {
                    result[i] = Integer.parseInt(part);
                } catch (NumberFormatException e) {
                    return null;
                }
            }
        }
        return result;
    }

    private static int[] requireVersion(String version) {
        int[] numbers = parseVersion(version);
        if (numbers == null) {
            throw new IllegalArgumentException("Invalid version: " + version);
        }
        return numbers;
    }

    private static String stripTrailingSlash(String value) {
        String result = value == null ? "" : value.trim();
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    record VersionRange(int[] low, int[] high, boolean lowInclusive, boolean highInclusive) {
        boolean contains(int[] version) {
            int lowCompare = compare(version, low);
            if (lowCompare < 0 || (lowCompare == 0 && !lowInclusive)) {
                return false;
            }
            int highCompare = compare(version, high);
            return highCompare < 0 || (highCompare == 0 && highInclusive);
        }

        boolean overlaps(VersionRange other) {
            int highVsLow = compare(high, other.low);
            if (highVsLow < 0) {
                return false;
            }
            if (highVsLow == 0 && !(highInclusive && other.lowInclusive)) {
                return false;
            }

            int otherHighVsLow = compare(other.high, low);
            if (otherHighVsLow < 0) {
                return false;
            }
            return otherHighVsLow != 0 || (other.highInclusive && lowInclusive);
        }
    }

    static int compare(int[] first, int[] second) {
        for (int i = 0; i < 3; i++) {
            int result = Integer.compare(first[i], second[i]);
            if (result != 0) {
                return result;
            }
        }
        return 0;
    }

    static Set<String> referencedFiles(MetadataMap map) {
        Set<String> files = new LinkedHashSet<>();
        for (MetadataMap.Entry entry : map.getMetaDataList()) {
            files.add(entry.getMetadataConfig());
        }
        return files;
    }
}
