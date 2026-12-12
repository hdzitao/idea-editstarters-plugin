package io.github.hdzitao.editstarters.initializr;

import io.github.hdzitao.editstarters.http.JsonHttp;
import io.github.hdzitao.editstarters.startspringio.MetadataMapper;
import io.github.hdzitao.editstarters.startspringio.StartSpringIoUrl;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Version;

import java.io.IOException;

/**
 * 请求start.spring.io初始化
 *
 * @version 3.2.0
 */
public class StartSpringInitializr implements Initializr {
    @Override
    public void initialize(InitializrRequest request, InitializrResponse response, InitializrChain chain) throws Exception {
        Version version = request.getVersion();
        String url = StartSpringIoUrl.metadataConfig(request.getUrl());

        MetadataConfig metadata;
        try {
            metadata = JsonHttp.get(url, MetadataConfig.class);
        } catch (IOException e) {
            throw new IOException("Failed to load Spring Initializr metadata: " + url, e);
        }
        if (metadata == null || !metadata.match(version)) {
            chain.initialize(request, response);
            return;
        }

        response.setSpringBoot(new MetadataMapper(version).map(metadata));
    }
}
