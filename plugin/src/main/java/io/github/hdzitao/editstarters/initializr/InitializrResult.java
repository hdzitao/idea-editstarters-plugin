package io.github.hdzitao.editstarters.initializr;

import io.github.hdzitao.editstarters.ohub.OHub;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import org.jetbrains.annotations.Nullable;

/**
 * 初始化结果
 *
 * @version 5.0.0
 */
public final class InitializrResult {
    private final SpringBoot springBoot;
    private final OHub oHub;
    private final boolean fromCache;
    private final long cacheUpdateTime;

    public InitializrResult(SpringBoot springBoot, @Nullable OHub oHub, boolean fromCache, long cacheUpdateTime) {
        this.springBoot = springBoot;
        this.oHub = oHub;
        this.fromCache = fromCache;
        this.cacheUpdateTime = cacheUpdateTime;
    }

    public SpringBoot getSpringBoot() {
        return springBoot;
    }

    public @Nullable OHub getOHub() {
        return oHub;
    }

    public boolean hasOHub() {
        return oHub != null;
    }

    public boolean isFromCache() {
        return fromCache;
    }

    public long getCacheUpdateTime() {
        return cacheUpdateTime;
    }
}
