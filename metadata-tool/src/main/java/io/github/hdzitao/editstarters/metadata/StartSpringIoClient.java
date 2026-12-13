package io.github.hdzitao.editstarters.metadata;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.hdzitao.editstarters.version.Version;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * start.spring.io 当前 metadata 的读取。
 *
 * @version 5.0.0
 */
public final class StartSpringIoClient {
    private final HttpFetcher fetcher;
    private final String baseUrl;

    public StartSpringIoClient(String baseUrl) {
        this(new HttpFetcher(), baseUrl);
    }

    StartSpringIoClient(HttpFetcher fetcher, String baseUrl) {
        this.fetcher = fetcher;
        this.baseUrl = stripTrailingSlash(baseUrl);
    }

    public String fetchConfig() throws IOException {
        return fetcher.get(baseUrl + "/metadata/config");
    }

    /**
     * 当前稳定版本线（major.minor），按版本倒序
     */
    public static List<String> stableLines(String json) {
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
            Version version = VersionRanges.parse(id);
            if (version != null) {
                lines.add(version.getMajor() + "." + version.getMinor());
            }
        }

        List<String> result = new ArrayList<>(lines);
        result.sort((first, second) ->
                VersionRanges.parse(second + ".0").compareTo(VersionRanges.parse(first + ".0")));
        return result;
    }

    private static String stripTrailingSlash(String value) {
        String result = value == null ? "" : value.trim();
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }
}
