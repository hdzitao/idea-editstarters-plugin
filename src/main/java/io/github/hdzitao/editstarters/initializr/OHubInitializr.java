package io.github.hdzitao.editstarters.initializr;

import io.github.hdzitao.editstarters.ohub.OHubRepository;
import io.github.hdzitao.editstarters.ohub.OHubSource;
import io.github.hdzitao.editstarters.ohub.OHubVersion;
import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import io.github.hdzitao.editstarters.ohub.metadata.OHubMetaData;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.startspringio.MetadataMapper;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Version;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 旧版本初始化。
 * <p>
 * 优先使用设置页 Load 保存的版本映射；没有命中时再拉取源上的 metadata_map.json 分析。
 * 单个源失败不影响下一个源。
 *
 * @version 5.0.0
 */
public class OHubInitializr implements Initializr {
    private final OHubRepository repository;

    public OHubInitializr(OHubRepository repository) {
        this.repository = repository;
    }

    @Override
    public @Nullable InitializrResult initialize(InitializrRequest request) throws InitializrException {
        Version version = request.getVersion();
        List<OHubSource> candidates = request.getOHubCandidates();
        if (candidates.isEmpty()) {
            return null;
        }

        List<String> errors = new ArrayList<>();
        for (OHubSource source : candidates) {
            String error = null;

            // 1. 用户保存的版本配置
            try {
                InitializrResult saved = trySavedVersions(source, version);
                if (saved != null) {
                    return saved;
                }
            } catch (IOException | RuntimeException e) {
                error = message(e);
            }

            // 2. 兜底：拉取并分析 metadata_map.json
            try {
                InitializrResult analyzed = tryAnalyzeMap(source, version);
                if (analyzed != null) {
                    return analyzed;
                }
            } catch (IOException | RuntimeException e) {
                if (error == null) {
                    error = message(e);
                }
            }

            if (error != null) {
                errors.add(source.name() + ": " + error);
            }
        }

        if (!errors.isEmpty() && errors.size() == candidates.size()) {
            throw new InitializrException("Failed to load OHub metadata:\n" + String.join("\n", errors));
        }
        return null;
    }

    private @Nullable InitializrResult trySavedVersions(OHubSource source, Version version) throws IOException {
        OHubVersion saved = source.match(version);
        if (saved == null) {
            return null;
        }

        MetadataConfig metadata = repository.loadConfig(source, saved.metadataConfig());
        return result(metadata, version, source);
    }

    private @Nullable InitializrResult tryAnalyzeMap(OHubSource source, Version version) throws IOException {
        OHubBootVersion oHubBootVersion = repository.loadMap(source);
        OHubMetaData oHubMetaData = oHubBootVersion == null ? null : oHubBootVersion.match(version);
        if (oHubMetaData == null || StringUtils.isBlank(oHubMetaData.getMetadataConfig())) {
            return null;
        }

        MetadataConfig metadata = repository.loadConfig(source, oHubMetaData.getMetadataConfig());
        return result(metadata, version, source);
    }

    private @Nullable InitializrResult result(MetadataConfig metadata, Version version, OHubSource source) {
        if (metadata == null) {
            return null;
        }

        SpringBoot springBoot = new MetadataMapper(version).map(metadata);
        if (springBoot.getModules().isEmpty()) {
            return null;
        }
        return new InitializrResult(springBoot, source.name(), false, 0L);
    }

    private static String message(Exception e) {
        return StringUtils.defaultIfBlank(e.getMessage(), e.getClass().getSimpleName());
    }
}
