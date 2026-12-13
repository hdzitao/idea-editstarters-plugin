package io.github.hdzitao.editstarters.initializr;

import io.github.hdzitao.editstarters.cache.InitializrCache;
import io.github.hdzitao.editstarters.ohub.CustomVersion;
import io.github.hdzitao.editstarters.ohub.OHubSource;
import org.jetbrains.annotations.Nullable;

import java.util.stream.Collectors;

/**
 * 缓存装饰器
 *
 * @version 5.0.0
 */
public final class CachedInitializr implements Initializr {
    /**
     * Auto 选择的缓存键
     */
    private static final String AUTO_KEY = "auto";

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

        String customKey = request.getCustomVersions().stream()
                .filter(CustomVersion::enabled)
                .map(custom -> custom.id() + "@" + custom.location() + "#" + custom.versionRange())
                .collect(Collectors.joining("|"));
        if (!customKey.isEmpty()) {
            selectionKey = selectionKey + "|custom:" + customKey;
        }

        if (request.isEnableCache()) {
            InitializrCache.CachedMetadata cached = cache.get(url, version, selectionKey);
            if (cached != null) {
                return new InitializrResult(cached.springBoot(), cached.oHubName(), true, cached.updateTime());
            }
        }

        InitializrResult result = delegate.initialize(request);
        if (result != null && result.getSpringBoot() != null
                && !result.getSpringBoot().getModules().isEmpty()) {
            // 通用数据不记录 OHub 键，对任意选择都有效
            String oHubKey = result.hasOHub() ? selectionKey : null;
            cache.put(url, version, oHubKey, request.getSelectedOHubId(), result.getOHubName(),
                    result.getSpringBoot());
        }
        return result;
    }

    private static String selectionKey(InitializrRequest request) {
        OHubSource selected = request.getSelectedOHub();
        return selected == null ? AUTO_KEY : selected.selectionKey();
    }
}
