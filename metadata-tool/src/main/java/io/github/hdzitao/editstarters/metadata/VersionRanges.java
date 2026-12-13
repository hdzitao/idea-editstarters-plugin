package io.github.hdzitao.editstarters.metadata;

import io.github.hdzitao.editstarters.version.Version;
import io.github.hdzitao.editstarters.version.Versions;
import org.jetbrains.annotations.Nullable;

/**
 * 版本与版本区间工具。
 * <p>
 * 复用插件侧 {@link Versions} 的解析和比较语义（含 M/RC/SNAPSHOT 等 qualifier）。
 * 单版本范围按插件的“无上限”语义处理；metadata_map.json 里不允许这种写法，由 verify 拒绝。
 *
 * @version 5.0.0
 */
public final class VersionRanges {
    private VersionRanges() {
    }

    public static String fileName(String version) {
        Version numbers = require(version);
        return "metadata_config_" + numbers.getMajor() + "_" + numbers.getMinor() + "_0.json";
    }

    public static String lineRange(String version) {
        Version numbers = require(version);
        return "[" + numbers.getMajor() + "." + numbers.getMinor() + ".0,"
                + numbers.getMajor() + "." + (numbers.getMinor() + 1) + ".0)";
    }

    public static String line(String version) {
        Version numbers = require(version);
        return numbers.getMajor() + "." + numbers.getMinor();
    }

    public static @Nullable Version parse(String text) {
        String value = text == null ? "" : text.trim();
        if (value.matches("\\d+\\.\\d+")) {
            value = value + ".0";
        }
        try {
            return Versions.parse(value);
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static @Nullable VersionRange parseRange(String range) {
        String value = range == null ? "" : range.trim();
        if (value.isEmpty()) {
            return null;
        }

        char first = value.charAt(0);
        if (first == '[' || first == '(') {
            char last = value.charAt(value.length() - 1);
            if (last != ']' && last != ')') {
                return null;
            }
            String[] parts = value.substring(1, value.length() - 1).split(",", -1);
            if (parts.length != 2) {
                return null;
            }
            Version low = parse(parts[0]);
            Version high = parse(parts[1]);
            if (low == null || high == null) {
                return null;
            }
            return new VersionRange(low, first == '[', high, last == ']');
        }

        Version version = parse(value);
        return version == null ? null : new VersionRange(version, true, null, false);
    }

    public static Version require(String version) {
        Version numbers = parse(version);
        if (numbers == null) {
            throw new IllegalArgumentException("Invalid version: " + version);
        }
        return numbers;
    }

    public static final class VersionRange {
        private final Version low;
        private final boolean lowInclusive;
        private final @Nullable Version high;
        private final boolean highInclusive;

        public VersionRange(Version low, boolean lowInclusive, @Nullable Version high, boolean highInclusive) {
            this.low = low;
            this.lowInclusive = lowInclusive;
            this.high = high;
            this.highInclusive = highInclusive;
        }

        public Version getLow() {
            return low;
        }

        public boolean isLowInclusive() {
            return lowInclusive;
        }

        public @Nullable Version getHigh() {
            return high;
        }

        public boolean isHighInclusive() {
            return highInclusive;
        }

        public boolean contains(Version version) {
            int lowCompare = version.compareTo(low);
            if (lowCompare < 0 || (lowCompare == 0 && !lowInclusive)) {
                return false;
            }
            if (high == null) {
                return true;
            }
            int highCompare = version.compareTo(high);
            return highCompare < 0 || (highCompare == 0 && highInclusive);
        }

        public boolean overlaps(VersionRange other) {
            if (high != null) {
                int highVsLow = high.compareTo(other.low);
                if (highVsLow < 0 || (highVsLow == 0 && !(highInclusive && other.lowInclusive))) {
                    return false;
                }
            }
            if (other.high != null) {
                int otherHighVsLow = other.high.compareTo(low);
                if (otherHighVsLow < 0 || (otherHighVsLow == 0 && !(other.highInclusive && lowInclusive))) {
                    return false;
                }
            }
            return true;
        }
    }
}
