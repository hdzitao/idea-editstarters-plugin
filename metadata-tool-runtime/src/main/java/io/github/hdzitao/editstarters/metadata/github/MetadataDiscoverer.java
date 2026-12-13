package io.github.hdzitao.editstarters.metadata.github;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.hdzitao.editstarters.metadata.MetadataVerifier;
import io.github.hdzitao.editstarters.metadata.VersionRanges;
import io.github.hdzitao.editstarters.version.Version;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 自动定位某条 Spring Boot 版本线在 start.spring.io 仓库里的历史快照。
 * <p>
 * 只用官方 GitHub 数据：
 * <ol>
 *     <li>spring-projects/spring-boot 的 Release API 取 GA 日期；</li>
 *     <li>spring-io/start.spring.io 的 application.yml 提交历史；</li>
 *     <li>从新到旧做覆盖率校验，第一个命中的就是最终快照。</li>
 * </ol>
 *
 * @version 5.0.0
 */
public final class MetadataDiscoverer {
    private static final String BOOT_RELEASE_API =
            "https://api.github.com/repos/spring-projects/spring-boot/releases/tags/";
    private static final String START_SITE_COMMITS_API =
            "https://api.github.com/repos/spring-io/start.spring.io/commits";
    private static final String START_SITE_RAW =
            "https://raw.githubusercontent.com/spring-io/start.spring.io/";
    private static final String CONFIG_PATH = "start-site/src/main/resources/application.yml";

    private static final int PER_PAGE = 100;
    private static final int MAX_PAGES = 5;
    private static final int SINCE_BUFFER_DAYS = 7;
    private static final int UNTIL_BUFFER_DAYS = 14;

    private final GitHubApi api;

    public MetadataDiscoverer(GitHubApi api) {
        this.api = api;
    }

    public DiscoveredMetadata discover(String version) throws IOException {
        Version target = VersionRanges.require(version);
        String line = target.getMajor() + "." + target.getMinor();
        Instant released = releaseDate(line + ".0");
        Instant since = released.minus(SINCE_BUFFER_DAYS, ChronoUnit.DAYS);

        // 下一条版本线 GA 之后，当前线基本就从 start.spring.io 下架了；
        // 用它作为搜索上界，避免从今天开始往回扫大量无关提交。
        Instant nextLine = nextLineDate(target);
        Instant until = nextLine == null
                ? Instant.now()
                : nextLine.plus(UNTIL_BUFFER_DAYS, ChronoUnit.DAYS);
        Instant now = Instant.now();
        if (until.isAfter(now)) {
            until = now;
        }

        for (int page = 1; page <= MAX_PAGES; page++) {
            List<Commit> commits = listCommits(since, until, page);
            for (Commit commit : commits) {
                DiscoveredMetadata found = tryCommit(commit, version);
                if (found != null) {
                    return found;
                }
            }
            if (commits.size() < PER_PAGE) {
                break;
            }
        }

        throw new IOException("No official metadata snapshot for Spring Boot " + version
                + " between " + since + " and " + until);
    }

    private Instant releaseDate(String gaVersion) throws IOException {
        List<String> tags = Arrays.asList("v" + gaVersion, "v" + gaVersion + ".RELEASE");
        for (String tag : tags) {
            Instant date = tryReleaseDate(tag);
            if (date != null) {
                return date;
            }
        }
        throw new IOException("Cannot resolve the release date of Spring Boot " + gaVersion
                + " from GitHub Releases");
    }

    /**
     * 下一版本线的 GA 日期：先试 minor+1，再试 major+1；都不存在返回 null。
     */
    private Instant nextLineDate(Version target) {
        List<String> candidates = Arrays.asList(
                target.getMajor() + "." + (target.getMinor() + 1) + ".0",
                (target.getMajor() + 1) + ".0.0");
        for (String version : candidates) {
            for (String tag : Arrays.asList("v" + version, "v" + version + ".RELEASE")) {
                try {
                    Instant date = tryReleaseDate(tag);
                    if (date != null) {
                        return date;
                    }
                } catch (IOException ignored) {
                    // 继续尝试下一个版本
                }
            }
        }
        return null;
    }

    private Instant tryReleaseDate(String tag) throws IOException {
        try {
            JsonObject release = JsonParser.parseString(api.get(BOOT_RELEASE_API + tag)).getAsJsonObject();
            if (release.has("draft") && release.get("draft").getAsBoolean()) {
                return null;
            }
            if (release.has("prerelease") && release.get("prerelease").getAsBoolean()) {
                return null;
            }
            if (release.has("published_at") && !release.get("published_at").isJsonNull()) {
                return Instant.parse(release.get("published_at").getAsString());
            }
            return null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private List<Commit> listCommits(Instant since, Instant until, int page) throws IOException {
        String url = START_SITE_COMMITS_API
                + "?path=" + encode(CONFIG_PATH)
                + "&since=" + encode(since.toString())
                + "&until=" + encode(until.toString())
                + "&per_page=" + PER_PAGE
                + "&page=" + page;

        JsonElement root = JsonParser.parseString(api.get(url));
        if (!root.isJsonArray()) {
            return Collections.emptyList();
        }

        List<Commit> commits = new ArrayList<>();
        JsonArray array = root.getAsJsonArray();
        for (JsonElement element : array) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject object = element.getAsJsonObject();
            String sha = object.has("sha") ? object.get("sha").getAsString() : "";
            if (sha.isEmpty() || !object.has("commit") || !object.get("commit").isJsonObject()) {
                continue;
            }
            JsonObject commit = object.getAsJsonObject("commit");
            String date = commitDate(commit);
            commits.add(new Commit(sha, date));
        }
        return commits;
    }

    private DiscoveredMetadata tryCommit(Commit commit, String version) {
        String yaml;
        try {
            yaml = fetchRawWithRetry(START_SITE_RAW + commit.sha() + "/" + CONFIG_PATH);
        } catch (IOException e) {
            System.err.println("WARN: skip " + commit.sha() + ": " + e.getMessage());
            return null;
        }

        String json;
        try {
            json = YamlConverter.convert(yaml);
        } catch (RuntimeException e) {
            System.err.println("WARN: skip " + commit.sha() + ": " + e.getMessage());
            return null;
        }

        int applicable = MetadataVerifier.applicableCount(json, version);
        if (applicable == 0) {
            return null;
        }
        return new DiscoveredMetadata(commit.sha(), commit.date(), json, applicable);
    }

    private String fetchRawWithRetry(String url) throws IOException {
        IOException last = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                return api.get(url);
            } catch (IOException e) {
                last = e;
                try {
                    Thread.sleep(500L * attempt);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Interrupted while fetching " + url, interrupted);
                }
            }
        }
        throw last;
    }

    private static String commitDate(JsonObject commit) {
        JsonObject author = commit.has("author") && commit.get("author").isJsonObject()
                ? commit.getAsJsonObject("author") : null;
        if (author != null && author.has("date")) {
            return author.get("date").getAsString();
        }
        JsonObject committer = commit.has("committer") && commit.get("committer").isJsonObject()
                ? commit.getAsJsonObject("committer") : null;
        return committer != null && committer.has("date") ? committer.get("date").getAsString() : "";
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static final class Commit {
        private final String sha;
        private final String date;

        private Commit(String sha, String date) {
            this.sha = sha;
            this.date = date;
        }

        String sha() {
            return sha;
        }

        String date() {
            return date;
        }
    }

    public static final class DiscoveredMetadata {
        private final String commitSha;
        private final String commitDate;
        private final String json;
        private final int applicableCount;

        public DiscoveredMetadata(String commitSha, String commitDate, String json, int applicableCount) {
            this.commitSha = commitSha;
            this.commitDate = commitDate;
            this.json = json;
            this.applicableCount = applicableCount;
        }

        public String commitSha() {
            return commitSha;
        }

        public String commitDate() {
            return commitDate;
        }

        public String json() {
            return json;
        }

        public int applicableCount() {
            return applicableCount;
        }
    }
}
