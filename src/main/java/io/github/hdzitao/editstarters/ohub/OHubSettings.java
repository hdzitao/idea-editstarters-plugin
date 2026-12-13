package io.github.hdzitao.editstarters.ohub;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.RoamingType;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * 插件统一配置（应用级）。
 * <p>
 * Spring Initializr 地址、缓存开关、一个 OHub 地址，以及统一的 OHub 版本匹配表。
 *
 * @version 5.0.0
 */
@Service(Service.Level.APP)
@State(name = "EditStartersSettings",
        storages = @Storage(value = "editstarters.xml", roamingType = RoamingType.DISABLED))
public final class OHubSettings implements PersistentStateComponent<OHubSettings.State> {
    public static final String DEFAULT_URL = "https://start.spring.io/";
    public static final String DEFAULT_OHUB_URL =
            "https://raw.githubusercontent.com/hdzitao/idea-editstarters-plugin/master/bootVersion";

    public static class EntryState {
        private String id;
        private String name;
        private String versionRange;
        private String metadata;
        private boolean official;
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

        public String getMetadata() {
            return metadata;
        }

        public void setMetadata(String metadata) {
            this.metadata = metadata;
        }

        public boolean isOfficial() {
            return official;
        }

        public void setOfficial(boolean official) {
            this.official = official;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    public static class State {
        private List<EntryState> entries = new ArrayList<>();
        private boolean initialized;
        private String url;
        private boolean enableCache = true;
        private String ohubUrl;

        public List<EntryState> getEntries() {
            return entries;
        }

        public void setEntries(List<EntryState> entries) {
            this.entries = entries == null ? new ArrayList<>() : entries;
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

        public String getOhubUrl() {
            return ohubUrl;
        }

        public void setOhubUrl(String ohubUrl) {
            this.ohubUrl = ohubUrl;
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

    public String getOhubUrl() {
        return StringUtils.defaultIfBlank(state.getOhubUrl(), DEFAULT_OHUB_URL);
    }

    public void setOhubUrl(String ohubUrl) {
        state.setOhubUrl(StringUtils.trimToEmpty(ohubUrl));
    }

    public List<OHubVersionEntry> getEntries() {
        ensureInitialized();
        return toEntries(state.getEntries());
    }

    public void setEntries(List<OHubVersionEntry> entries) {
        state.setEntries(toStates(entries));
        state.setInitialized(true);
    }

    public void restoreDefaults() {
        state.setEntries(new ArrayList<>());
        state.setOhubUrl(null);
        state.setUrl(null);
        state.setEnableCache(true);
        state.setInitialized(true);
    }

    private void ensureInitialized() {
        if (!state.isInitialized()) {
            state.setInitialized(true);
        }
    }

    private static List<OHubVersionEntry> toEntries(List<EntryState> states) {
        List<OHubVersionEntry> entries = new ArrayList<>();
        if (states == null) {
            return entries;
        }
        for (EntryState state : states) {
            if (state == null) {
                continue;
            }
            entries.add(new OHubVersionEntry(state.getId(), state.getName(), state.getVersionRange(),
                    state.getMetadata(), state.isOfficial(), state.isEnabled()));
        }
        return entries;
    }

    private static List<EntryState> toStates(List<OHubVersionEntry> entries) {
        List<EntryState> states = new ArrayList<>();
        if (entries == null) {
            return states;
        }
        for (OHubVersionEntry entry : entries) {
            if (entry == null) {
                continue;
            }
            EntryState state = new EntryState();
            state.setId(entry.id());
            state.setName(entry.name());
            state.setVersionRange(entry.versionRange());
            state.setMetadata(entry.metadata());
            state.setOfficial(entry.official());
            state.setEnabled(entry.enabled());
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
