package io.github.hdzitao.editstarters.cache;

import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.RoamingType;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.openapi.project.Project;
import com.intellij.util.xmlb.annotations.OptionTag;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * 缓存
 *
 * @version 5.0.0
 */
@State(name = "editstarters-initializr-cache",
        storages = @Storage(value = "editstarters/initializr-cache.xml", roamingType = RoamingType.DISABLED))
public class InitializrCache implements PersistentStateComponent<InitializrCache.State> {

    public static InitializrCache getInstance(Project project) {
        return project.getService(InitializrCache.class);
    }

    /**
     * 缓存bean
     */
    public static class State {
        private static final int CURRENT_CACHE_VERSION = 2;

        @OptionTag(converter = SpringBootConverter.class)
        private SpringBoot springBoot;
        private String url;
        private String oHubKey;
        private String oHubId;
        private String oHubName;
        private String version;
        private long updateTime;
        private int cacheVersion = CURRENT_CACHE_VERSION;

        public SpringBoot getSpringBoot() {
            return springBoot;
        }

        public void setSpringBoot(SpringBoot springBoot) {
            this.springBoot = springBoot;
        }

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getOHubKey() {
            return oHubKey;
        }

        public void setOHubKey(String oHubKey) {
            this.oHubKey = oHubKey;
        }

        public String getOHubId() {
            return oHubId;
        }

        public void setOHubId(String oHubId) {
            this.oHubId = oHubId;
        }

        public String getOHubName() {
            return oHubName;
        }

        public void setOHubName(String oHubName) {
            this.oHubName = oHubName;
        }

        public String getVersion() {
            return version;
        }

        public void setVersion(String version) {
            this.version = version;
        }

        public long getUpdateTime() {
            return updateTime;
        }

        public void setUpdateTime(long updateTime) {
            this.updateTime = updateTime;
        }

        public int getCacheVersion() {
            return cacheVersion;
        }

        public void setCacheVersion(int cacheVersion) {
            this.cacheVersion = cacheVersion;
        }
    }

    public static class SpringBootConverter extends JSONConverter<SpringBoot> {
    }

    /**
     * 缓存命中结果
     */
    public record CachedMetadata(SpringBoot springBoot, @Nullable String oHubName, long updateTime) {
    }

    private State state;

    /**
     * 缓存是否有效
     */
    public boolean enable() {
        return state != null && StringUtils.isNoneBlank(state.url);
    }

    /**
     * 获取缓存
     *
     * @param selectionKey 当前源选择；通用数据对任意选择都有效，OHub 数据只在 selectionKey 相同时有效
     */
    public @Nullable CachedMetadata get(String url, String version, String selectionKey) {
        if (!enable()
                || state.cacheVersion != State.CURRENT_CACHE_VERSION
                || !Objects.equals(url, state.url)
                || !Objects.equals(version, state.version)
                || state.springBoot == null) {
            return null;
        }

        // 非 OHub 数据对所有 OHub 选择都有效
        if (state.oHubKey == null) {
            return new CachedMetadata(state.springBoot, null, state.updateTime);
        }

        return Objects.equals(state.oHubKey, selectionKey)
                ? new CachedMetadata(state.springBoot, state.oHubName, state.updateTime)
                : null;
    }

    /**
     * 更新缓存
     */
    public void put(String url, String version, @Nullable String selectionKey,
                    @Nullable String oHubId, @Nullable String oHubName, SpringBoot springBoot) {
        if (!enable()) {
            state = new State();
        }

        state.cacheVersion = State.CURRENT_CACHE_VERSION;
        state.url = url;
        state.version = version;
        state.oHubKey = selectionKey;
        state.oHubId = selectionKey == null ? null : oHubId;
        state.oHubName = selectionKey == null ? null : oHubName;
        state.springBoot = springBoot;
        state.updateTime = System.currentTimeMillis();
    }

    /**
     * 清空项目缓存
     */
    public void clear() {
        state = new State();
    }

    /**
     * 获取url
     */
    public String getUrl() {
        if (enable() && StringUtils.isNotEmpty(state.url)) {
            return state.url;
        }

        return "https://start.spring.io/";
    }

    /**
     * 获取更新时间
     */
    public long getUpdateTime() {
        if (enable()) {
            return state.updateTime;
        }

        return 0L;
    }

    /**
     * 上次选择的 OHub 源 id，用于对话框预选
     */
    public @Nullable String getOHubId() {
        return enable() ? state.oHubId : null;
    }

    @Nullable
    @Override
    public InitializrCache.State getState() {
        return state;
    }

    @Override
    public void loadState(@NotNull InitializrCache.State state) {
        this.state = state;
    }

}
