package io.github.hdzitao.editstarters.ohub;

import io.github.hdzitao.editstarters.version.Version;
import io.github.hdzitao.editstarters.version.Versions;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Pattern;

/**
 * 用户自定义的版本映射：名称 + 版本范围 + 一份 metadata JSON（本地文件或 HTTP）。
 *
 * @version 5.0.0
 */
public record CustomVersion(String id, String name, String versionRange, String location, boolean enabled) {
    private static final Pattern RANGE = Pattern.compile("^[\\[(].+,\\s*.+[\\])]$");

    public CustomVersion {
        id = StringUtils.defaultIfBlank(id, name);
        name = StringUtils.defaultString(name);
        versionRange = StringUtils.trimToEmpty(versionRange);
        location = StringUtils.trimToEmpty(location);
    }

    public boolean isRemote() {
        return location.startsWith("http://") || location.startsWith("https://");
    }

    public boolean matches(Version version) {
        return enabled && Versions.matchRange(versionRange, version);
    }

    public static @Nullable String validate(String name, String range, String location) {
        if (StringUtils.isBlank(name)) {
            return "Name must not be empty.";
        }
        String value = StringUtils.trimToEmpty(range);
        if (!RANGE.matcher(value).matches()) {
            return "Version range must look like [3.5.0,3.6.0)";
        }
        try {
            Versions.parseRange(value);
        } catch (RuntimeException e) {
            return "Invalid version range: " + value;
        }

        String target = StringUtils.trimToEmpty(location);
        if (target.isEmpty()) {
            return "Metadata file or URL must not be empty.";
        }

        if (target.startsWith("http://") || target.startsWith("https://")) {
            try {
                URI uri = URI.create(target);
                if (StringUtils.isBlank(uri.getHost())) {
                    return "Invalid URL: " + target;
                }
            } catch (IllegalArgumentException e) {
                return "Invalid URL: " + target;
            }
            return null;
        }

        try {
            Path path = target.startsWith("file:") ? Paths.get(URI.create(target)) : Paths.get(target);
            if (!path.isAbsolute()) {
                return "Local file must use an absolute path: " + target;
            }
            if (!Files.isRegularFile(path)) {
                return "File not found: " + target;
            }
        } catch (RuntimeException e) {
            return "Invalid file path: " + target;
        }
        return null;
    }
}
