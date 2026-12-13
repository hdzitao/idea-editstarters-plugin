package io.github.hdzitao.editstarters.ohub;

import io.github.hdzitao.editstarters.version.Version;
import io.github.hdzitao.editstarters.version.Versions;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 旧版本 metadata 数据源。
 * <p>
 * location 支持 http(s) 基础地址，或本地目录（绝对路径 / file: URI）。
 * versions 是用户在设置页 Load 后保存下来的版本映射；运行时优先使用它。
 *
 * @version 5.0.0
 */
public record OHubSource(String id, String name, String location, boolean enabled,
                         List<OHubVersion> versions, boolean masterEnable, long loadedAt) {
    public static final String DEFAULT_ID = "github";
    public static final String DEFAULT_NAME = "GitHub";
    public static final String DEFAULT_LOCATION =
            "https://raw.githubusercontent.com/hdzitao/idea-editstarters-plugin/master/bootVersion";

    /**
     * 只允许简单文件名，避免路径穿越
     */
    private static final Pattern METADATA_FILE = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]*");

    public OHubSource(String id, String name, String location, boolean enabled) {
        this(id, name, location, enabled, List.of(), true, 0L);
    }

    public OHubSource {
        id = StringUtils.defaultIfBlank(id, name);
        name = StringUtils.defaultString(name);
        location = stripTrailingSlash(StringUtils.trimToEmpty(location));
        versions = versions == null ? List.of() : List.copyOf(versions);
    }

    public static OHubSource defaultGithub() {
        return new OHubSource(DEFAULT_ID, DEFAULT_NAME, DEFAULT_LOCATION, true);
    }

    public boolean isRemote() {
        return location.startsWith("http://") || location.startsWith("https://");
    }

    public String metadataMapLocation() {
        return metadataLocation("metadata_map.json");
    }

    public String metadataLocation(String fileName) {
        String name = StringUtils.trimToEmpty(fileName);
        if (!METADATA_FILE.matcher(name).matches()) {
            throw new IllegalArgumentException("Invalid OHub metadata file: " + fileName);
        }

        if (isRemote()) {
            return location + "/" + name;
        }
        return toPath(location).resolve(name).toString();
    }

    /**
     * 在保存的版本列表里按顺序找第一个匹配项
     */
    public @Nullable OHubVersion match(Version version) {
        if (!masterEnable || version == null) {
            return null;
        }
        for (OHubVersion entry : versions) {
            if (entry.enabled() && Versions.matchRange(entry.versionRange(), version)) {
                return entry;
            }
        }
        return null;
    }

    /**
     * 缓存键：源 id + 实际地址，改地址后缓存自动失效
     */
    public String selectionKey() {
        return id + "@" + location;
    }

    /**
     * 校验 location，合法返回 null
     */
    public static @Nullable String validateLocation(String location) {
        String value = StringUtils.trimToEmpty(location);
        if (value.isEmpty()) {
            return "Location is empty";
        }

        if (value.startsWith("http://") || value.startsWith("https://")) {
            try {
                URI uri = URI.create(value);
                if (StringUtils.isBlank(uri.getHost())) {
                    return "Invalid URL: " + location;
                }
            } catch (IllegalArgumentException e) {
                return "Invalid URL: " + location;
            }
            return null;
        }

        // 拒绝未知 scheme；Windows 盘符（C:\ / C:/）不是 scheme
        if (value.matches("^[A-Za-z][A-Za-z0-9+.-]*:.*")
                && !value.startsWith("file:")
                && !value.matches("^[A-Za-z]:[\\\\/].*")) {
            return "Unsupported scheme: " + location;
        }

        try {
            Path path = value.startsWith("file:")
                    ? Paths.get(URI.create(value))
                    : Paths.get(value);
            if (!path.isAbsolute()) {
                return "Local path must be absolute: " + location;
            }
        } catch (RuntimeException e) {
            return "Invalid local path: " + location;
        }
        return null;
    }

    public static Path toPath(String location) {
        if (location.startsWith("file:")) {
            return Paths.get(URI.create(location)).toAbsolutePath().normalize();
        }
        return Paths.get(location).toAbsolutePath().normalize();
    }

    private static String stripTrailingSlash(String value) {
        if (value.startsWith("http://") || value.startsWith("https://")) {
            int end = value.length();
            while (end > "https://".length() && value.charAt(end - 1) == '/') {
                end--;
            }
            return value.substring(0, end);
        }
        return value;
    }

    @Override
    public String toString() {
        return name;
    }
}
