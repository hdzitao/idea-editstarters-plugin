package io.github.hdzitao.editstarters.initializr;

import com.google.gson.Gson;
import com.intellij.util.io.HttpRequests;
import io.github.hdzitao.editstarters.ohub.OHub;
import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import io.github.hdzitao.editstarters.ohub.metadata.OHubMetaData;
import io.github.hdzitao.editstarters.startspringio.MetadataMapper;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Version;
import org.apache.commons.lang3.StringUtils;

/**
 * 旧版本初始化
 *
 * @version 3.2.0
 */
public class OHubInitializr implements Initializr {
    private final Gson gson = new Gson();

    @Override
    public void initialize(InitializrRequest request, InitializrResponse response, InitializrChain chain) throws Exception {
        Version version = request.getVersion();
        OHub oHub = request.getSelectedOHub();

        if (oHub == null) {
            chain.initialize(request, response);
            return;
        }

        // 初始化旧版本配置
        String metadataMapUrl = oHub.getMetadataMapUrl();
        OHubBootVersion oHubBootVersion = HttpRequests.request(metadataMapUrl).connect(req ->
                gson.fromJson(req.readString(), OHubBootVersion.class));
        if (oHubBootVersion == null) {
            chain.initialize(request, response);
            return;
        }

        OHubMetaData oHubMetaData = oHubBootVersion.match(version);
        if (oHubMetaData == null || StringUtils.isBlank(oHubMetaData.getMetadataConfig())) {
            chain.initialize(request, response);
            return;
        }

        // 获取旧版本metadata
        String metadataUrl = oHub.getMetadataUrl(oHubMetaData.getMetadataConfig());
        MetadataConfig metadata = HttpRequests.request(metadataUrl).connect(req ->
                gson.fromJson(req.readString(), MetadataConfig.class));
        if (metadata == null) {
            chain.initialize(request, response);
            return;
        }

        // 使用start.spring.io的 metadata 结构解析
        response.setSpringBoot(new MetadataMapper(version).map(metadata));
        response.setEnableOHub(true);
        response.setOHub(oHub);
    }
}
