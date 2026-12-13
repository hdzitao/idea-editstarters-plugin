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
        DefaultOHubRepository repository = new DefaultOHubRepository();
        Initializr pipeline = new InitializrPipeline(
                new CustomVersionInitializr(repository),
                new StartSpringInitializr(),
                new OHubInitializr(repository));
        return new CachedInitializr(pipeline).initialize(request);
    }
}
