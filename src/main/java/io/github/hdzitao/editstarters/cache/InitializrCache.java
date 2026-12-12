package io.github.hdzitao.editstarters.cache;

import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.RoamingType;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.openapi.project.Project;
import com.intellij.util.xmlb.annotations.OptionTag;
import io.github.hdzitao.editstarters.ohub.GitHub;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * 缓存
 *
 * @version 3.2.0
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
        @OptionTag(converter = SpringBootConverter.class)
        private SpringBoot springBoot;
        private String url;
        private String oHub;
        private String version;
        private long updateTime;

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

        public String getOHub() {
            return oHub;
        }

        public void setOHub(String oHub) {
            this.oHub = oHub;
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
     * @param selectedOHubName 当前选择的 OHub 名称；通用数据对任意选择都有效，OHub 数据只在同名时有效
     */
    public @Nullable CachedMetadata get(String url, String version, @Nullable String selectedOHubName) {
        // 检查缓存
        if (!enable()
                || !Objects.equals(url, state.url)
                || !Objects.equals(version, state.version)
                || state.springBoot == null) {
            return null;
        }

        // 非 OHub 数据对所有 OHub 选择都有效
        if (state.oHub == null) {
            return new CachedMetadata(state.springBoot, null, state.updateTime);
        }

        // OHub 数据只在选择同一 OHub 时有效
        return Objects.equals(state.oHub, selectedOHubName)
                ? new CachedMetadata(state.springBoot, state.oHub, state.updateTime)
                : null;
    }

    /**
     * 更新缓存
     */
    public void put(String url, String version, @Nullable String oHubName, SpringBoot springBoot) {
        if (!enable()) {
            state = new State();
        }

        state.url = url;
        state.version = version;
        state.oHub = oHubName;
        state.springBoot = springBoot;
        state.updateTime = System.currentTimeMillis();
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
     * 获取ohub
     */
    public String getOHubName() {
        if (enable() && StringUtils.isNotEmpty(state.oHub)) {
            return state.oHub;
        }

        return GitHub.NAME;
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
