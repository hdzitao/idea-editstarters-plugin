package io.github.hdzitao.editstarters.initializr;

import io.github.hdzitao.editstarters.ohub.OHubRepository;
import io.github.hdzitao.editstarters.ohub.OHubSource;
import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import io.github.hdzitao.editstarters.ohub.metadata.OHubMetaData;
import io.github.hdzitao.editstarters.startspringio.MetadataMapper;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.version.Version;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 旧版本初始化：按源顺序尝试，单个源失败不影响下一个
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
            try {
                OHubBootVersion oHubBootVersion = repository.loadMap(source);
                OHubMetaData oHubMetaData = oHubBootVersion == null ? null : oHubBootVersion.match(version);
                if (oHubMetaData == null || StringUtils.isBlank(oHubMetaData.getMetadataConfig())) {
                    continue;
                }

                MetadataConfig metadata = repository.loadConfig(source, oHubMetaData.getMetadataConfig());
                if (metadata == null) {
                    continue;
                }

                SpringBoot springBoot = new MetadataMapper(version).map(metadata);
                if (springBoot.getModules().isEmpty()) {
                    continue;
                }

                return new InitializrResult(springBoot, source.name(), false, 0L);
            } catch (IOException | RuntimeException e) {
                errors.add(source.name() + ": " + StringUtils.defaultIfBlank(e.getMessage(), e.getClass().getSimpleName()));
            }
        }

        // 所有源都失败时才报错；有源正常返回“不支持该版本”则走统一的未找到提示
        if (!errors.isEmpty() && errors.size() == candidates.size()) {
            throw new InitializrException("Failed to load OHub metadata:\n" + String.join("\n", errors));
        }
        return null;
    }
}
