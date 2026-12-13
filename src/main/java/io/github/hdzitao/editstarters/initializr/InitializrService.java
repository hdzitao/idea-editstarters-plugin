package io.github.hdzitao.editstarters.initializr;

import io.github.hdzitao.editstarters.ohub.DefaultOHubRepository;
import org.jetbrains.annotations.Nullable;

/**
 * 初始化入口
 *
 * @version 5.0.0
 */
public final class InitializrService {
    private InitializrService() {
    }

    public static @Nullable InitializrResult load(InitializrRequest request) throws InitializrException {
        Initializr pipeline = new InitializrPipeline(
                new StartSpringInitializr(),
                new OHubInitializr(new DefaultOHubRepository()));
        return new CachedInitializr(pipeline).initialize(request);
    }
}
