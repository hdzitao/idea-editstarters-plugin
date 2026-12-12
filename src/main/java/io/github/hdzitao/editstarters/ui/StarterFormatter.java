package io.github.hdzitao.editstarters.ui;

import io.github.hdzitao.editstarters.springboot.Starter;
import org.apache.commons.lang3.StringUtils;

/**
 * starter 展示文本
 *
 * @version 5.0.0
 */
public final class StarterFormatter {
    private StarterFormatter() {
    }

    public static String point(Starter starter) {
        return StringUtils.defaultString(starter.getGroupId())
                + " > " + StringUtils.defaultString(starter.getArtifactId());
    }

    public static String description(Starter starter) {
        return StringUtils.defaultString(starter.getName())
                + "\n\n" + StringUtils.defaultString(starter.getDescription());
    }
}
