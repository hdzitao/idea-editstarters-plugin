package io.github.hdzitao.editstarters.ui;

import io.github.hdzitao.editstarters.springboot.Starter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 选中状态与增删 diff（以 groupId:artifactId 为键）
 *
 * @version 5.0.0
 */
public final class StarterSelection {
    private final Map<String, Starter> initial = new LinkedHashMap<>();
    private final Map<String, Starter> selected = new LinkedHashMap<>();

    public StarterSelection(Collection<Starter> initialSelected) {
        for (Starter starter : initialSelected) {
            if (starter != null) {
                initial.put(starter.point(), starter);
                selected.put(starter.point(), starter);
            }
        }
    }

    public boolean isSelected(Starter starter) {
        return starter != null && selected.containsKey(starter.point());
    }

    public void add(Starter starter) {
        if (starter != null) {
            selected.put(starter.point(), starter);
        }
    }

    public void remove(Starter starter) {
        if (starter != null) {
            selected.remove(starter.point());
        }
    }

    /**
     * 新增项：当前选中但初始不存在
     */
    public Collection<Starter> additions() {
        List<Starter> result = new ArrayList<>();
        selected.forEach((point, starter) -> {
            if (!initial.containsKey(point)) {
                result.add(starter);
            }
        });
        return result;
    }

    /**
     * 删除项：初始存在但当前未选中
     */
    public Collection<Starter> removals() {
        List<Starter> result = new ArrayList<>();
        initial.forEach((point, starter) -> {
            if (!selected.containsKey(point)) {
                result.add(starter);
            }
        });
        return result;
    }
}
