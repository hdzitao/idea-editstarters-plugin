package io.github.hdzitao.editstarters.ui;

import io.github.hdzitao.editstarters.springboot.Starter;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * starter 搜索
 *
 * @version 5.0.0
 */
public final class StarterSearch {
    private StarterSearch() {
    }

    public static String key(Starter starter) {
        return (StringUtils.defaultString(starter.getGroupId()) + ":"
                + StringUtils.defaultString(starter.getArtifactId()) + "\t"
                + StringUtils.defaultString(starter.getName())).toLowerCase(Locale.ROOT);
    }

    public static List<Starter> filter(Collection<Starter> starters, String keyword) {
        if (StringUtils.isBlank(keyword)) {
            return new ArrayList<>(starters);
        }

        String searchKey = keyword.toLowerCase(Locale.ROOT);
        return starters.stream()
                .filter(starter -> key(starter).contains(searchKey))
                .collect(Collectors.toList());
    }
}
