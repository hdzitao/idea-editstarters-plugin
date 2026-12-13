package io.github.hdzitao.editstarters.ohub;

/**
 * gitee
 *
 * @version 5.0.0
 */
public class Gitee extends OHub {
    public static final String NAME = "Gitee";

    @Override
    protected String basePath() {
        return "https://gitee.com/hdzitao/idea-editstarters-plugin/raw/master/bootVersion";
    }

    @Override
    public String getName() {
        return NAME;
    }
}
