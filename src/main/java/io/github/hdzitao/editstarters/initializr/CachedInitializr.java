package io.github.hdzitao.editstarters.initializr;

import io.github.hdzitao.editstarters.cache.InitializrCache;
import io.github.hdzitao.editstarters.ohub.OHubVersionEntry;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

import java.util.stream.Collectors;

/**
 * 缓存装饰器
 *
 * @version 5.0.0
 */
public final class CachedInitializr implements Initializr {
    private final Initializr delegate;

    public CachedInitializr(Initializr delegate) {
        this.delegate = delegate;
    }

    @Override
    public @Nullable InitializrResult initialize(InitializrRequest request) throws InitializrException {
        InitializrCache cache = InitializrCache.getInstance(request.getProject());
        String url = request.getUrl();
        String version = request.getVersion().getOriginalText();
        String selectionKey = selectionKey(request);

        if (request.isEnableCache()) {
            InitializrCache.CachedMetadata cached = cache.get(url, version, selectionKey);
            if (cached != null) {
                return new InitializrResult(cached.springBoot(), cached.oHubName(), true, cached.updateTime());
            }
        }

        InitializrResult result = delegate.initialize(request);
        if (result != null && result.getSpringBoot() != null
                && !result.getSpringBoot().getModules().isEmpty()) {
            cache.put(url, version, result.hasOHub() ? selectionKey : null, null,
                    result.getOHubName(), result.getSpringBoot());
        }
        return result;
    }

    private static String selectionKey(InitializrRequest request) {
        String entries = request.getOhubVersions().stream()
                .filter(OHubVersionEntry::enabled)
                .map(entry -> entry.id() + "@" + entry.metadata() + "#" + entry.versionRange()
                        + "#" + entry.official())
                .collect(Collectors.joining("|"));
        return "ohub:" + StringUtils.defaultString(request.getOhubUrl()) + "|" + entries;
    }
}
