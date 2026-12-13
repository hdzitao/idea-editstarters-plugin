package io.github.hdzitao.editstarters.initializr;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 按顺序尝试各个数据源，返回第一个处理结果
 *
 * @version 5.0.0
 */
public final class InitializrPipeline implements Initializr {
    private final List<Initializr> sources;

    public InitializrPipeline(Initializr... sources) {
        this.sources = List.of(sources);
    }

    @Override
    public @Nullable InitializrResult initialize(InitializrRequest request) throws InitializrException {
        for (Initializr source : sources) {
            InitializrResult result = source.initialize(request);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}
