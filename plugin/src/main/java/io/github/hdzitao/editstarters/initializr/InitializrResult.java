package io.github.hdzitao.editstarters.initializr;

import io.github.hdzitao.editstarters.springboot.SpringBoot;
import org.jetbrains.annotations.Nullable;

/**
 * 初始化结果
 *
 * @version 5.0.0
 */
public final class InitializrResult {
    private final SpringBoot springBoot;
    private final String oHubName;
    private final boolean fromCache;
    private final long cacheUpdateTime;

    public InitializrResult(SpringBoot springBoot, @Nullable String oHubName, boolean fromCache, long cacheUpdateTime) {
        this.springBoot = springBoot;
        this.oHubName = oHubName;
        this.fromCache = fromCache;
        this.cacheUpdateTime = cacheUpdateTime;
    }

    public SpringBoot getSpringBoot() {
        return springBoot;
    }

    public @Nullable String getOHubName() {
        return oHubName;
    }

    public boolean hasOHub() {
        return oHubName != null;
    }

    public boolean isFromCache() {
        return fromCache;
    }

    public long getCacheUpdateTime() {
        return cacheUpdateTime;
    }
}
