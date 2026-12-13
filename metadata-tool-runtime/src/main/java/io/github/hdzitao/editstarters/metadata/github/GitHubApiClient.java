package io.github.hdzitao.editstarters.metadata.github;

import io.github.hdzitao.editstarters.metadata.HttpFetcher;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 带认证的 GitHub 读取。
 * <p>
 * CI 中通过 GITHUB_TOKEN / GH_TOKEN 提高 API 限额；本地未设置时按匿名访问。
 *
 * @version 5.0.0
 */
public final class GitHubApiClient implements GitHubApi {
    private final HttpFetcher fetcher = new HttpFetcher();
    private final String token;

    public GitHubApiClient() {
        this(firstNonBlank(System.getenv("GITHUB_TOKEN"), System.getenv("GH_TOKEN")));
    }

    GitHubApiClient(String token) {
        this.token = token;
    }

    @Override
    public String get(String url) throws IOException {
        Map<String, String> headers = new LinkedHashMap<>();
        if (url.contains("api.github.com")) {
            headers.put("Accept", "application/vnd.github+json");
        }
        if (token != null && !token.trim().isEmpty()) {
            headers.put("Authorization", "Bearer " + token);
        }
        return fetcher.get(url, headers);
    }

    private static String firstNonBlank(String first, String second) {
        if (first != null && !first.trim().isEmpty()) {
            return first;
        }
        return second == null || second.trim().isEmpty() ? null : second;
    }
}
