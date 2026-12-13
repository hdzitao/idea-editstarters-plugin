package io.github.hdzitao.editstarters.initializr;

import io.github.hdzitao.editstarters.cache.InitializrCache;
import io.github.hdzitao.editstarters.ohub.OHub;
import org.jetbrains.annotations.Nullable;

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
        OHub selectedOHub = request.getSelectedOHub();
        String selectedOHubName = selectedOHub == null ? null : selectedOHub.getName();

        if (request.isEnableCache()) {
            InitializrCache.CachedMetadata cached = cache.get(url, version, selectedOHubName);
            if (cached != null) {
                // 缓存命中时才可能带 OHub；此时 selectedOHub 必然与缓存同名
                OHub sourceOHub = cached.oHubName() == null ? null : selectedOHub;
                return new InitializrResult(cached.springBoot(), sourceOHub, true, cached.updateTime());
            }
        }

        InitializrResult result = delegate.initialize(request);
        if (result != null && result.getSpringBoot() != null
                && !result.getSpringBoot().getModules().isEmpty()) {
            String oHubName = result.hasOHub() ? result.getOHub().getName() : null;
            cache.put(url, version, oHubName, result.getSpringBoot());
        }
        return result;
    }
}
