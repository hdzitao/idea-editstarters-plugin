package io.github.hdzitao.editstarters.startspringio;

import org.apache.commons.lang3.StringUtils;

/**
 * start.spring.io metadata 地址
 *
 * @version 5.0.0
 */
public final class StartSpringIoUrl {
    private static final String CONFIG_PATH = "/metadata/config";

    private StartSpringIoUrl() {
    }

    public static String metadataConfig(String baseUrl) {
        String url = StringUtils.trimToEmpty(baseUrl);

        int query = url.indexOf('?');
        if (query >= 0) {
            url = url.substring(0, query);
        }
        int fragment = url.indexOf('#');
        if (fragment >= 0) {
            url = url.substring(0, fragment);
        }
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }

        return url.endsWith(CONFIG_PATH) ? url : url + CONFIG_PATH;
    }
}
