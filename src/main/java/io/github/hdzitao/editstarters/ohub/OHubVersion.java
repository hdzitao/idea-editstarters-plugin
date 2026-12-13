package io.github.hdzitao.editstarters.ohub;

/**
 * 从 OHub 源加载并保存下来的一条版本映射。
 *
 * @version 5.0.0
 */
public record OHubVersion(String versionRange, String metadataConfig, boolean enabled) {
    public OHubVersion {
        versionRange = versionRange == null ? "" : versionRange.trim();
        metadataConfig = metadataConfig == null ? "" : metadataConfig.trim();
    }
}
