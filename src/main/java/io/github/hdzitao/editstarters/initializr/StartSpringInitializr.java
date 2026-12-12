package io.github.hdzitao.editstarters.initializr;

import com.google.gson.Gson;
import com.intellij.util.io.HttpRequests;
import io.github.hdzitao.editstarters.startspringio.MetadataMapper;
import io.github.hdzitao.editstarters.startspringio.StartSpringIoUrl;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Version;

/**
 * 请求start.spring.io初始化
 *
 * @version 3.2.0
 */
public class StartSpringInitializr implements Initializr {
    private final Gson gson = new Gson();

    @Override
    public void initialize(InitializrRequest request, InitializrResponse response, InitializrChain chain) throws Exception {
        Version version = request.getVersion();
        String url = StartSpringIoUrl.metadataConfig(request.getUrl());

        MetadataConfig metadata = HttpRequests.request(url).accept("application/json").connect(req ->
                gson.fromJson(req.readString(), MetadataConfig.class));
        if (metadata == null || !metadata.match(version)) {
            chain.initialize(request, response);
            return;
        }

        response.setSpringBoot(new MetadataMapper(version).map(metadata));
    }
}
