package io.github.hdzitao.editstarters.metadata;

import java.util.Locale;

/**
 * 版本与版本区间工具。
 * <p>
 * 只服务于 metadata-tool 的索引/校验，插件侧使用自己的 {@code Versions}。
 *
 * @version 5.0.0
 */
public final class VersionRanges {
    private VersionRanges() {
    }

    public static String fileName(String version) {
        Version numbers = require(version);
        return "metadata_config_" + numbers.major() + "_" + numbers.minor() + "_0.json";
    }

    public static String lineRange(String version) {
        Version numbers = require(version);
        return "[" + numbers.major() + "." + numbers.minor() + ".0,"
                + numbers.major() + "." + (numbers.minor() + 1) + ".0)";
    }

    public static String line(String version) {
        Version numbers = require(version);
        return numbers.major() + "." + numbers.minor();
    }

    public static Version parse(String text) {
        String value = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        if (value.isEmpty()) {
            return null;
        }

        String[] parts = value.split("\\.");
        int[] numbers = new int[3];
        for (int i = 0; i < parts.length && i < 3; i++) {
            String part = parts[i].replaceAll("[^0-9x]", "");
            if (part.equals("x")) {
                numbers[i] = 999;
            } else if (part.isEmpty()) {
                return null;
            } else {
                try {
                    numbers[i] = Integer.parseInt(part);
                } catch (NumberFormatException e) {
                    return null;
                }
            }
        }
        return new Version(numbers[0], numbers[1], numbers[2]);
    }

    public static VersionRange parseRange(String range) {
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
            return new VersionRange(low, high, first == '[', last == ']');
        }

        // 单版本在工具里按精确匹配处理；插件里它是无上限的，verify 会拒绝这种写法
        Version version = parse(value);
        return version == null ? null : new VersionRange(version, version, true, true);
    }

    static Version require(String version) {
        Version numbers = parse(version);
        if (numbers == null) {
            throw new IllegalArgumentException("Invalid version: " + version);
        }
        return numbers;
    }

    public record Version(int major, int minor, int patch) implements Comparable<Version> {
        @Override
        public int compareTo(Version other) {
            int result = Integer.compare(major, other.major);
            if (result != 0) {
                return result;
            }
            result = Integer.compare(minor, other.minor);
            return result != 0 ? result : Integer.compare(patch, other.patch);
        }
    }

    public record VersionRange(Version low, Version high, boolean lowInclusive, boolean highInclusive) {
        public boolean contains(Version version) {
            int lowCompare = version.compareTo(low);
            if (lowCompare < 0 || (lowCompare == 0 && !lowInclusive)) {
                return false;
            }
            int highCompare = version.compareTo(high);
            return highCompare < 0 || (highCompare == 0 && highInclusive);
        }

        public boolean overlaps(VersionRange other) {
            int highVsLow = high.compareTo(other.low);
            if (highVsLow < 0) {
                return false;
            }
            if (highVsLow == 0 && !(highInclusive && other.lowInclusive)) {
                return false;
            }

            int otherHighVsLow = other.high.compareTo(low);
            if (otherHighVsLow < 0) {
                return false;
            }
            return otherHighVsLow != 0 || (other.highInclusive && lowInclusive);
        }
    }
}
