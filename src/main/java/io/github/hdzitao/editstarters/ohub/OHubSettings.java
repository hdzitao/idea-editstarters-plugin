package io.github.hdzitao.editstarters.ohub;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.RoamingType;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 插件统一配置（应用级）。
 * <p>
 * 包含 Spring Initializr 地址、缓存开关、OHub 源和默认 OHub 选择。
 *
 * @version 5.0.0
 */
@Service(Service.Level.APP)
@State(name = "EditStartersSettings",
        storages = @Storage(value = "editstarters.xml", roamingType = RoamingType.DISABLED))
public final class OHubSettings implements PersistentStateComponent<OHubSettings.State> {
    public static final String DEFAULT_URL = "https://start.spring.io/";

    public static class VersionState {
        private String versionRange;
        private String metadataConfig;
        private boolean enabled = true;

        public String getVersionRange() {
            return versionRange;
        }

        public void setVersionRange(String versionRange) {
            this.versionRange = versionRange;
        }

        public String getMetadataConfig() {
            return metadataConfig;
        }

        public void setMetadataConfig(String metadataConfig) {
            this.metadataConfig = metadataConfig;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    public static class SourceState {
        private String id;
        private String name;
        private String location;
        private boolean enabled = true;
        private List<VersionState> versions = new ArrayList<>();
        private boolean masterEnable = true;
        private long loadedAt;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getLocation() {
            return location;
        }

        public void setLocation(String location) {
            this.location = location;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public List<VersionState> getVersions() {
            return versions;
        }

        public void setVersions(List<VersionState> versions) {
            this.versions = versions == null ? new ArrayList<>() : versions;
        }

        public boolean isMasterEnable() {
            return masterEnable;
        }

        public void setMasterEnable(boolean masterEnable) {
            this.masterEnable = masterEnable;
        }

        public long getLoadedAt() {
            return loadedAt;
        }

        public void setLoadedAt(long loadedAt) {
            this.loadedAt = loadedAt;
        }
    }

    public static class CustomVersionState {
        private String id;
        private String name;
        private String versionRange;
        private String location;
        private boolean enabled = true;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getVersionRange() {
            return versionRange;
        }

        public void setVersionRange(String versionRange) {
            this.versionRange = versionRange;
        }

        public String getLocation() {
            return location;
        }

        public void setLocation(String location) {
            this.location = location;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    public static class State {
        private List<SourceState> sources = new ArrayList<>();
        private List<CustomVersionState> customVersions = new ArrayList<>();
        private boolean initialized;
        private String url;
        private boolean enableCache = true;
        private String selectedOHubId;

        public List<SourceState> getSources() {
            return sources;
        }

        public void setSources(List<SourceState> sources) {
            this.sources = sources == null ? new ArrayList<>() : sources;
        }

        public List<CustomVersionState> getCustomVersions() {
            return customVersions;
        }

        public void setCustomVersions(List<CustomVersionState> customVersions) {
            this.customVersions = customVersions == null ? new ArrayList<>() : customVersions;
        }

        public boolean isInitialized() {
            return initialized;
        }

        public void setInitialized(boolean initialized) {
            this.initialized = initialized;
        }

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public boolean isEnableCache() {
            return enableCache;
        }

        public void setEnableCache(boolean enableCache) {
            this.enableCache = enableCache;
        }

        public String getSelectedOHubId() {
            return selectedOHubId;
        }

        public void setSelectedOHubId(String selectedOHubId) {
            this.selectedOHubId = selectedOHubId;
        }
    }

    private State state = new State();

    public static OHubSettings getInstance() {
        return ApplicationManager.getApplication().getService(OHubSettings.class);
    }

    public String getUrl() {
        return StringUtils.defaultIfBlank(state.getUrl(), DEFAULT_URL);
    }

    public void setUrl(String url) {
        state.setUrl(StringUtils.trimToEmpty(url));
    }

    public boolean isEnableCache() {
        return state.isEnableCache();
    }

    public void setEnableCache(boolean enableCache) {
        state.setEnableCache(enableCache);
    }

    /**
     * 默认 OHub 选择；null 表示 Auto
     */
    public @Nullable String getSelectedOHubId() {
        return state.getSelectedOHubId();
    }

    public void setSelectedOHubId(@Nullable String selectedOHubId) {
        state.setSelectedOHubId(selectedOHubId);
    }

    /**
     * 全部源（含 disabled）
     */
    public List<OHubSource> getSources() {
        ensureInitialized();
        return toSources(state.getSources());
    }

    /**
     * 可用的源：启用且 location 合法
     */
    public List<OHubSource> getEnabledSources() {
        return getSources().stream()
                .filter(OHubSource::enabled)
                .filter(source -> OHubSource.validateLocation(source.location()) == null)
                .toList();
    }

    public void setSources(List<OHubSource> sources) {
        state.setSources(toStates(sources));
        state.setInitialized(true);

        // 选中的源被删除时回退到 Auto
        String selected = state.getSelectedOHubId();
        if (selected != null && sources.stream().noneMatch(source -> selected.equals(source.id()))) {
            state.setSelectedOHubId(null);
        }
    }

    public void restoreDefaults() {
        setSources(List.of(OHubSource.defaultGithub()));
        state.setUrl(null);
        state.setEnableCache(true);
        state.setSelectedOHubId(null);
    }

    public List<CustomVersion> getCustomVersions() {
        return toCustomVersions(state.getCustomVersions());
    }

    public void setCustomVersions(List<CustomVersion> customVersions) {
        state.setCustomVersions(toCustomVersionStates(customVersions));
    }

    private void ensureInitialized() {
        if (!state.isInitialized()) {
            state.setSources(toStates(List.of(OHubSource.defaultGithub())));
            state.setInitialized(true);
        }
    }

    private static List<OHubSource> toSources(List<SourceState> states) {
        List<OHubSource> sources = new ArrayList<>();
        if (states == null) {
            return sources;
        }
        for (SourceState source : states) {
            if (source == null) {
                continue;
            }
            sources.add(new OHubSource(source.getId(), source.getName(), source.getLocation(),
                    source.isEnabled(), toVersions(source.getVersions()), source.isMasterEnable(),
                    source.getLoadedAt()));
        }
        return sources;
    }

    private static List<OHubVersion> toVersions(List<VersionState> states) {
        List<OHubVersion> versions = new ArrayList<>();
        if (states == null) {
            return versions;
        }
        for (VersionState version : states) {
            if (version == null) {
                continue;
            }
            versions.add(new OHubVersion(version.getVersionRange(), version.getMetadataConfig(),
                    version.isEnabled()));
        }
        return versions;
    }

    private static List<SourceState> toStates(List<OHubSource> sources) {        List<SourceState> states = new ArrayList<>();
        if (sources == null) {
            return states;
        }
        for (OHubSource source : sources) {
            if (source == null) {
                continue;
            }
            SourceState state = new SourceState();
            state.setId(source.id());
            state.setName(source.name());
            state.setLocation(source.location());
            state.setEnabled(source.enabled());
            state.setVersions(toVersionStates(source.versions()));
            state.setMasterEnable(source.masterEnable());
            state.setLoadedAt(source.loadedAt());
            states.add(state);
        }
        return states;
    }

    private static List<VersionState> toVersionStates(List<OHubVersion> versions) {
        List<VersionState> states = new ArrayList<>();
        if (versions == null) {
            return states;
        }
        for (OHubVersion version : versions) {
            if (version == null) {
                continue;
            }
            VersionState state = new VersionState();
            state.setVersionRange(version.versionRange());
            state.setMetadataConfig(version.metadataConfig());
            state.setEnabled(version.enabled());
            states.add(state);
        }
        return states;
    }

    private static List<CustomVersion> toCustomVersions(List<CustomVersionState> states) {
        List<CustomVersion> versions = new ArrayList<>();
        if (states == null) {
            return versions;
        }
        for (CustomVersionState state : states) {
            if (state == null) {
                continue;
            }
            versions.add(new CustomVersion(state.getId(), state.getName(), state.getVersionRange(),
                    state.getLocation(), state.isEnabled()));
        }
        return versions;
    }

    private static List<CustomVersionState> toCustomVersionStates(List<CustomVersion> versions) {
        List<CustomVersionState> states = new ArrayList<>();
        if (versions == null) {
            return states;
        }
        for (CustomVersion version : versions) {
            if (version == null) {
                continue;
            }
            CustomVersionState state = new CustomVersionState();
            state.setId(version.id());
            state.setName(version.name());
            state.setVersionRange(version.versionRange());
            state.setLocation(version.location());
            state.setEnabled(version.enabled());
            states.add(state);
        }
        return states;
    }

    @Override
    public @NotNull State getState() {
        ensureInitialized();
        return state;
    }

    @Override
    public void loadState(@NotNull State state) {
        this.state = state == null ? new State() : state;
    }
}
