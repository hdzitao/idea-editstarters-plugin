package io.github.hdzitao.editstarters.ohub;

import io.github.hdzitao.editstarters.version.Version;
import io.github.hdzitao.editstarters.version.VersionRange;
import io.github.hdzitao.editstarters.version.Versions;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * OHub 统一匹配表中的一条版本映射。
 * <p>
 * official=true：metadata 是文件名，运行时拼到 OHub 地址下；
 * official=false：metadata 是用户提供的完整文件路径或 HTTP(S) 地址。
 *
 * @version 5.0.0
 */
public final class OHubVersionEntry {
    private static final Pattern METADATA_FILE = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]*");
    private static final Pattern RANGE = Pattern.compile("^[\\[(].+,\\s*.+[\\])]$");

    private final String id;
    private final String name;
    private final String versionRange;
    private final String metadata;
    private final boolean official;
    private final boolean enabled;

    public OHubVersionEntry(String id, String name, String versionRange, String metadata,
                            boolean official, boolean enabled) {
        this.id = StringUtils.defaultIfBlank(id, name);
        this.name = StringUtils.defaultString(name);
        this.versionRange = StringUtils.trimToEmpty(versionRange);
        this.metadata = StringUtils.trimToEmpty(metadata);
        this.official = official;
        this.enabled = enabled;
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String versionRange() {
        return versionRange;
    }

    public String metadata() {
        return metadata;
    }

    public boolean official() {
        return official;
    }

    public boolean enabled() {
        return enabled;
    }

    public boolean matches(Version version) {
        return enabled && Versions.matchRange(versionRange, version);
    }

    /**
     * 解析实际要读取的 metadata 位置
     */
    public String resolveLocation(String ohubUrl) {
        if (!official) {
            return metadata;
        }
        if (!METADATA_FILE.matcher(metadata).matches()) {
            throw new IllegalArgumentException("Invalid metadata file: " + metadata);
        }
        return stripTrailingSlash(ohubUrl) + "/" + metadata;
    }

    public static @Nullable String validateUser(String name, String range, String metadata) {
        String nameRangeError = validateNameAndRange(name, range);
        if (nameRangeError != null) {
            return nameRangeError;
        }

        String target = StringUtils.trimToEmpty(metadata);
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

    public static @Nullable String validateNameAndRange(String name, String range) {
        if (StringUtils.isBlank(name)) {
            return "Name must not be empty.";
        }
        String value = StringUtils.trimToEmpty(range);
        if (!RANGE.matcher(value).matches()) {
            return "Version range must look like [3.5.0,3.6.0)";
        }
        return validateVersionRange(value);
    }

    public static @Nullable String validateOfficial(String range, String file) {
        if (StringUtils.isBlank(range)) {
            return "Empty version range in metadata_map.json";
        }
        String rangeError = validateVersionRange(StringUtils.trimToEmpty(range));
        if (rangeError != null) {
            return rangeError;
        }
        if (!METADATA_FILE.matcher(StringUtils.trimToEmpty(file)).matches()) {
            return "Invalid metadata file: " + file;
        }
        return null;
    }

    private static @Nullable String validateVersionRange(String value) {
        try {
            VersionRange parsed = Versions.parseRange(value);
            if (parsed.getLowerVersion() != null && parsed.getHigherVersion() != null) {
                int comparison = parsed.getLowerVersion().compareTo(parsed.getHigherVersion());
                if (comparison > 0 || (comparison == 0
                        && (!parsed.isLowerInclusive() || !parsed.isHigherInclusive()))) {
                    return "Version range must not be empty: " + value;
                }
            }
        } catch (RuntimeException e) {
            return "Invalid version range: " + value;
        }
        return null;
    }

    public static String stripTrailingSlash(String value) {
        String result = value == null ? "" : value.trim();
        while (result.length() > 1 && result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    public static Path toPath(String location) {
        if (location.startsWith("file:")) {
            return Paths.get(URI.create(location)).toAbsolutePath().normalize();
        }
        return Paths.get(location).toAbsolutePath().normalize();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof OHubVersionEntry)) {
            return false;
        }
        OHubVersionEntry that = (OHubVersionEntry) o;
        return official == that.official
                && enabled == that.enabled
                && Objects.equals(id, that.id)
                && Objects.equals(name, that.name)
                && Objects.equals(versionRange, that.versionRange)
                && Objects.equals(metadata, that.metadata);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, versionRange, metadata, official, enabled);
    }

    @Override
    public String toString() {
        return name;
    }
}
