package io.github.hdzitao.editstarters.metadata.github;

import java.io.IOException;

/**
 * GitHub 读取接口，便于测试替换。
 *
 * @version 5.0.0
 */
@FunctionalInterface
public interface GitHubApi {
    String get(String url) throws IOException;
}
