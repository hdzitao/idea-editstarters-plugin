package io.github.hdzitao.editstarters.metadata.github;

import com.google.gson.Gson;
import io.github.hdzitao.editstarters.metadata.MetadataMap;
import org.yaml.snakeyaml.Yaml;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 把 start.spring.io 的 application.yml 快照转换成插件使用的 metadata/config JSON。
 * <p>
 * 历史 YAML 里字段同时存在 camelCase 和 kebab-case，这里统一归一化。
 *
 * @version 5.0.0
 */
public final class YamlConverter {
    private static final Gson GSON = MetadataMap.gson();

    private YamlConverter() {
    }

    public static String convert(String yaml) {
        for (Object document : new Yaml().loadAll(yaml)) {
            if (document instanceof Map<?, ?> root && root.get("initializr") instanceof Map<?, ?> initializr) {
                return convertInitializr(initializr);
            }
        }
        throw new IllegalArgumentException("No 'initializr' section found in YAML");
    }

    private static String convertInitializr(Map<?, ?> initializr) {
        Map<String, Object> configuration = new LinkedHashMap<>();
        configuration.put("env", normalize(initializr.get("env")));

        Map<String, Object> dependencies = new LinkedHashMap<>();
        dependencies.put("content", normalize(initializr.get("dependencies")));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("configuration", configuration);
        result.put("dependencies", dependencies);
        return GSON.toJson(result);
    }

    private static Object normalize(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = normalizeKey(String.valueOf(entry.getKey()));
                Object normalized = normalize(entry.getValue());
                // 历史 YAML 里 BOM mapping 的 repositories 可能是单个字符串
                if ("repositories".equals(key) && normalized instanceof String) {
                    normalized = List.of(normalized);
                }
                result.put(key, normalized);
            }
            return result;
        }
        if (value instanceof List<?> list) {
            List<Object> result = new ArrayList<>(list.size());
            for (Object item : list) {
                result.add(normalize(item));
            }
            return result;
        }
        return value;
    }

    private static String normalizeKey(String key) {
        return switch (key) {
            case "group-id" -> "groupId";
            case "artifact-id" -> "artifactId";
            case "version-property" -> "versionProperty";
            case "compatibility-range", "version-range" -> "compatibilityRange";
            case "snapshot-enabled" -> "snapshotEnabled";
            default -> key;
        };
    }
}
