package io.github.hdzitao.editstarters.initializr;


import io.github.hdzitao.editstarters.cache.InitializrCache;
import io.github.hdzitao.editstarters.springboot.SpringBoot;

/**
 * 缓存初始化
 *
 * @version 3.2.0
 */
public class CacheInitializr implements Initializr {
    @Override
    public void initialize(InitializrRequest request, InitializrResponse response, InitializrChain chain) throws Exception {
        String url = request.getUrl();
        String version = request.getVersion().getOriginalText();
        InitializrCache initializrCache = InitializrCache.getInstance(request.getProject());
        String selectedOHubName = request.getSelectedOHub() == null ? null : request.getSelectedOHub().getName();

        if (request.isEnableCache()) {
            // 如果启用缓存,检查缓存
            SpringBoot springBoot = initializrCache.getSpringBoot(url, version, selectedOHubName);
            if (springBoot != null) {
                response.setEnableCache(true);
                response.setCacheUpdateTime(initializrCache.getUpdateTime());
                response.setSpringBoot(springBoot);
                if (initializrCache.isOHubCache()) {
                    response.setEnableOHub(true);
                    response.setOHub(request.getSelectedOHub());
                }
                return;
            }
        }
        // 不启用缓存,或缓存为空,继续执行
        chain.initialize(request, response);
        // 执行完后,缓存最新的结果（空结果不缓存，避免后续一直命中无效数据）
        if (response.getSpringBoot() != null && !response.getSpringBoot().getModules().isEmpty()) {
            String effectiveOHubName = response.isEnableOHub() && response.getOHub() != null
                    ? response.getOHub().getName() : null;
            initializrCache.putSpringBoot(url, version, effectiveOHubName, response.getSpringBoot());
        }
    }
}
