package io.github.hdzitao.editstarters.initializr;

import io.github.hdzitao.editstarters.http.JsonHttp;
import io.github.hdzitao.editstarters.ohub.OHub;
import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import io.github.hdzitao.editstarters.ohub.metadata.OHubMetaData;
import io.github.hdzitao.editstarters.startspringio.MetadataMapper;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Version;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * 旧版本初始化
 *
 * @version 3.2.0
 */
public class OHubInitializr implements Initializr {
    @Override
    public @Nullable InitializrResult initialize(InitializrRequest request) throws InitializrException {
        Version version = request.getVersion();
        OHub oHub = request.getSelectedOHub();
        if (oHub == null) {
            return null;
        }

        // 初始化旧版本配置
        String metadataMapUrl = oHub.getMetadataMapUrl();
        OHubBootVersion oHubBootVersion;
        try {
            oHubBootVersion = JsonHttp.get(metadataMapUrl, OHubBootVersion.class);
        } catch (IOException e) {
            throw new InitializrException("Failed to load OHub metadata map: " + metadataMapUrl, e);
        }
        if (oHubBootVersion == null) {
            return null;
        }

        OHubMetaData oHubMetaData = oHubBootVersion.match(version);
        if (oHubMetaData == null || StringUtils.isBlank(oHubMetaData.getMetadataConfig())) {
            return null;
        }

        // 获取旧版本metadata
        String metadataUrl = oHub.getMetadataUrl(oHubMetaData.getMetadataConfig());
        MetadataConfig metadata;
        try {
            metadata = JsonHttp.get(metadataUrl, MetadataConfig.class);
        } catch (IOException e) {
            throw new InitializrException("Failed to load OHub metadata: " + metadataUrl, e);
        }
        if (metadata == null) {
            return null;
        }

        // 使用start.spring.io的 metadata 结构解析
        return new InitializrResult(new MetadataMapper(version).map(metadata), oHub, false, 0L);
    }
}
