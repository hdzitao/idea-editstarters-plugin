package io.github.hdzitao.editstarters.initializr;

import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 按顺序尝试各个数据源，返回第一个处理结果。
 * 单个源失败时继续尝试下一个，全部失败才聚合抛出。
 *
 * @version 5.0.0
 */
public final class InitializrPipeline implements Initializr {
    private final List<Initializr> sources;

    public InitializrPipeline(Initializr... sources) {
        this.sources = Arrays.asList(sources);
    }

    @Override
    public @Nullable InitializrResult initialize(InitializrRequest request) throws InitializrException {
        List<String> errors = new ArrayList<>();
        for (Initializr source : sources) {
            try {
                InitializrResult result = source.initialize(request);
                if (result != null) {
                    return result;
                }
            } catch (InitializrException | RuntimeException e) {
                errors.add(StringUtils.defaultIfBlank(e.getMessage(), e.getClass().getSimpleName()));
            }
        }

        if (!errors.isEmpty()) {
            throw new InitializrException("All metadata sources failed:\n" + String.join("\n", errors));
        }
        return null;
    }
}
