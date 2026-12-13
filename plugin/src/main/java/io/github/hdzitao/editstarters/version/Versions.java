package io.github.hdzitao.editstarters.version;

import io.github.hdzitao.editstarters.version.Version.Qualifier;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 拷贝自 spring-io/initializr,删除不必要功能
 */
public final class Versions {
    private Versions() {
    }

    private static final Pattern VERSION_REGEX = Pattern.compile("^(\\d+)\\.(\\d+|x)\\.(\\d+|x)(?:([.|-])([^0-9]+)(\\d+)?)?$");

    private static final Pattern RANGE_REGEX = Pattern.compile("([(\\[])(.*),(.*)([)\\]])");

    public static Version parse(String text) {
        if (text == null) {
            throw new IllegalArgumentException("Version text must not be null");
        }
        Matcher matcher = VERSION_REGEX.matcher(text.trim());
        if (!matcher.find()) {
            throw new UnsupportedOperationException("Unsupported version format: " + text);
        }
        Integer major = Integer.valueOf(matcher.group(1));
        String minorStr = matcher.group(2);
        Integer minor = ("x".equals(minorStr) ? 999 : Integer.parseInt(minorStr));
        String patchStr = matcher.group(3);
        Integer patch = ("x".equals(patchStr) ? 999 : Integer.parseInt(patchStr));
        Qualifier qualifier = parseQualifier(matcher);
        return new Version(major, minor, patch, qualifier, text);
    }

    public static VersionRange parseRange(String text) {
        if (text == null) {
            throw new IllegalArgumentException("Version range text must not be null");
        }
        Matcher matcher = RANGE_REGEX.matcher(text.trim());
        if (!matcher.matches()) {
            // 尝试单版本匹配
            Version version = parse(text);
            return new VersionRange(version, true, null, true, text);
        }
        boolean lowerInclusive = matcher.group(1).equals("[");
        Version lowerVersion = parse(matcher.group(2));
        Version higherVersion = parse(matcher.group(3));
        boolean higherInclusive = matcher.group(4).equals("]");
        return new VersionRange(lowerVersion, lowerInclusive, higherVersion, higherInclusive, text);
    }

    /**
     * 版本范围是否匹配；空范围或格式错误返回 false
     */
    public static boolean matchRange(String range, Version version) {
        if (range == null || range.trim().isEmpty() || version == null) {
            return false;
        }
        try {
            return parseRange(range).match(version);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private static Qualifier parseQualifier(Matcher matcher) {
        String qualifierSeparator = matcher.group(4);
        String qualifierId = matcher.group(5);
        if (qualifierSeparator != null && !qualifierSeparator.trim().isEmpty()
                && qualifierId != null && !qualifierId.trim().isEmpty()) {
            String versionString = matcher.group(6);
            return new Qualifier(qualifierId, (versionString != null) ? Integer.valueOf(versionString) : null,
                    qualifierSeparator);
        }
        return null;
    }
}
