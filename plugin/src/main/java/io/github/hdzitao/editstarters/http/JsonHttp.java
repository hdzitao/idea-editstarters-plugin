package io.github.hdzitao.editstarters.http;

import com.google.gson.Gson;
import com.intellij.util.io.HttpRequests;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * JSON HTTP 请求
 *
 * @version 5.0.0
 */
public final class JsonHttp {
    private static final Gson GSON = new Gson();
    private static final int CONNECT_TIMEOUT_MS = 5_000;
    private static final int READ_TIMEOUT_MS = 15_000;

    private JsonHttp() {
    }

    public static <T> @Nullable T get(String url, Class<T> type) throws IOException {
        return HttpRequests.request(url)
                .accept(HttpRequests.JSON_CONTENT_TYPE)
                .connectTimeout(CONNECT_TIMEOUT_MS)
                .readTimeout(READ_TIMEOUT_MS)
                .connect(request -> fromJson(request.readString(), type));
    }

    public static <T> @Nullable T fromJson(String json, Class<T> type) {
        return GSON.fromJson(json, type);
    }
}
