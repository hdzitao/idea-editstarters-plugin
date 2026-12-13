package io.github.hdzitao.editstarters.initializr;

import com.intellij.openapi.diagnostic.Logger;
import io.github.hdzitao.editstarters.ohub.CustomVersion;
import io.github.hdzitao.editstarters.ohub.OHubRepository;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.startspringio.MetadataMapper;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Version;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * 用户自定义版本：名称 + 版本范围 + 一份本地/HTTP metadata JSON。
 *
 * @version 5.0.0
 */
public class CustomVersionInitializr implements Initializr {
    private static final Logger LOG = Logger.getInstance(CustomVersionInitializr.class);

    private final OHubRepository repository;

    public CustomVersionInitializr(OHubRepository repository) {
        this.repository = repository;
    }

    @Override
    public @Nullable InitializrResult initialize(InitializrRequest request) throws InitializrException {
        Version version = request.getVersion();
        for (CustomVersion custom : request.getCustomVersions()) {
            if (!custom.matches(version)) {
                continue;
            }

            try {
                MetadataConfig metadata = repository.loadConfigDirect(custom.location());
                if (metadata == null) {
                    continue;
                }

                SpringBoot springBoot = new MetadataMapper(version).map(metadata);
                if (!springBoot.getModules().isEmpty()) {
                    return new InitializrResult(springBoot, custom.name(), false, 0L);
                }
            } catch (IOException | RuntimeException e) {
                LOG.warn("Failed to load custom version " + custom.name() + " from " + custom.location(), e);
            }
        }
        return null;
    }
}
