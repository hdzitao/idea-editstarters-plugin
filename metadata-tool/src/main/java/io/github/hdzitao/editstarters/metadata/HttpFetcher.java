package io.github.hdzitao.editstarters.metadata;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;

/**
 * 简单 HTTP 读取
 *
 * @version 5.0.0
 */
public final class HttpFetcher {
    private static final int MAX_REDIRECTS = 5;

    public String get(String url) throws IOException {
        return get(url, Collections.<String, String>emptyMap());
    }

    public String get(String url, Map<String, String> headers) throws IOException {
        URL current = new URL(url);
        for (int redirects = 0; redirects <= MAX_REDIRECTS; redirects++) {
            HttpURLConnection connection = (HttpURLConnection) current.openConnection();
            connection.setConnectTimeout(10 * 1000);
            connection.setReadTimeout(30 * 1000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestMethod("GET");
            connection.setRequestProperty("User-Agent", "editstarters-metadata-tool");
            for (Map.Entry<String, String> header : headers.entrySet()) {
                connection.setRequestProperty(header.getKey(), header.getValue());
            }

            try {
                int status = connection.getResponseCode();
                if (status >= 300 && status < 400) {
                    String location = connection.getHeaderField("Location");
                    if (location == null) {
                        throw new IOException("HTTP " + status + " without Location for " + url);
                    }
                    current = new URL(current, location);
                    continue;
                }
                if (status / 100 != 2) {
                    throw new IOException("HTTP " + status + " for " + url);
                }
                try (InputStream in = connection.getInputStream()) {
                    return readAll(in);
                }
            } finally {
                connection.disconnect();
            }
        }
        throw new IOException("Too many redirects for " + url);
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
