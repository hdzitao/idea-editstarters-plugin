package io.github.hdzitao.editstarters.initializr;

import io.github.hdzitao.editstarters.http.JsonHttp;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.startspringio.MetadataMapper;
import io.github.hdzitao.editstarters.startspringio.StartSpringIoUrl;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Version;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * 请求start.spring.io初始化
 *
 * @version 3.2.0
 */
public class StartSpringInitializr implements Initializr {
    @Override
    public @Nullable InitializrResult initialize(InitializrRequest request) throws InitializrException {
        Version version = request.getVersion();
        String url = StartSpringIoUrl.metadataConfig(request.getUrl());

        MetadataConfig metadata;
        try {
            metadata = JsonHttp.get(url, MetadataConfig.class);
        } catch (IOException e) {
            throw new InitializrException("Failed to load Spring Initializr metadata: " + url, e);
        }
        if (metadata == null || !metadata.match(version)) {
            return null;
        }

        SpringBoot springBoot = new MetadataMapper(version).map(metadata);
        if (springBoot.getModules().isEmpty()) {
            return null;
        }

        return new InitializrResult(springBoot, null, false, 0L);
    }
}
