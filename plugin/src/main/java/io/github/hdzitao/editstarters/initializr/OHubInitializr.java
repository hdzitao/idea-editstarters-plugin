package io.github.hdzitao.editstarters.initializr;

import io.github.hdzitao.editstarters.ohub.OHubRepository;
import io.github.hdzitao.editstarters.ohub.OHubVersionEntry;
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
 * 旧版本初始化：使用统一的 OHub 版本匹配表。
 * <p>
 * 表里可以同时有官方加载的条目和用户自定义条目，按表顺序匹配；
 * 如果表里还没有官方条目，运行时再拉一次 OHub 地址下的 metadata_map.json 兜底。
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
        String ohubUrl = StringUtils.trimToEmpty(request.getOhubUrl());
        List<OHubVersionEntry> entries = request.getOhubVersions();

        List<String> errors = new ArrayList<>();
        boolean hasOfficial = entries.stream().anyMatch(OHubVersionEntry::official);

        for (OHubVersionEntry entry : entries) {
            if (!entry.matches(version)) {
                continue;
            }
            try {
                InitializrResult result = result(
                        repository.loadConfig(entry.resolveLocation(ohubUrl)), version, entry.name());
                if (result != null) {
                    return result;
                }
            } catch (IOException | RuntimeException e) {
                errors.add(entry.name() + ": " + message(e));
            }
        }

        if (!hasOfficial && StringUtils.isNotBlank(ohubUrl)) {
            try {
                InitializrResult result = analyzeMap(ohubUrl, version);
                if (result != null) {
                    return result;
                }
            } catch (IOException | RuntimeException e) {
                errors.add("OHub: " + message(e));
            }
        }

        if (!errors.isEmpty()) {
            throw new InitializrException("Failed to load OHub metadata:\n" + String.join("\n", errors));
        }
        return null;
    }

    private @Nullable InitializrResult analyzeMap(String ohubUrl, Version version) throws IOException {
        String base = OHubVersionEntry.stripTrailingSlash(ohubUrl);
        OHubBootVersion map = repository.loadMap(base + "/metadata_map.json");
        OHubMetaData metadata = map == null ? null : map.match(version);
        if (metadata == null || OHubVersionEntry.validateOfficial(
                metadata.getVersionRange(), metadata.getMetadataConfig()) != null) {
            return null;
        }

        return result(repository.loadConfig(base + "/" + metadata.getMetadataConfig()), version, "OHub");
    }

    private @Nullable InitializrResult result(MetadataConfig metadata, Version version, String name) {
        if (metadata == null) {
            return null;
        }

        SpringBoot springBoot = new MetadataMapper(version).map(metadata);
        if (springBoot.getModules().isEmpty()) {
            return null;
        }
        return new InitializrResult(springBoot, name, false, 0L);
    }

    private static String message(Exception e) {
        return StringUtils.defaultIfBlank(e.getMessage(), e.getClass().getSimpleName());
    }
}
