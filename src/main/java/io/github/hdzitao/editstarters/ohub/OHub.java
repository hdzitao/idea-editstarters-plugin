package io.github.hdzitao.editstarters.ohub;

import org.apache.commons.lang3.StringUtils;

import java.util.regex.Pattern;

/**
 * spring boot旧版本处理
 *
 * @version 5.0.0
 */
public abstract class OHub {
    /**
     * 只允许简单文件名，避免路径穿越或绝对路径
     */
    private static final Pattern METADATA_FILE = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]*");

    /**
     * 基础url（不带尾部斜杠）
     */
    protected abstract String basePath();

    /**
     * 名字
     */
    public abstract String getName();

    /**
     * metadata_map路径
     */
    public final String getMetadataMapUrl() {
        return basePath() + "/metadata_map.json";
    }

    /**
     * 获取metadata路径
     */
    public final String getMetadataUrl(String fileName) {
        String name = StringUtils.trimToEmpty(fileName);
        if (!METADATA_FILE.matcher(name).matches()) {
            throw new IllegalArgumentException("Invalid OHub metadata file: " + fileName);
        }
        return basePath() + "/" + name;
    }

    /**
     * 默认支持的OHub
     */
    public static OHub[] defaults() {
        return new OHub[]{new GitHub(), new Gitee()};
    }

    @Override
    public final String toString() {
        return getName();
    }
}
