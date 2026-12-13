package io.github.hdzitao.editstarters.ohub;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.RoamingType;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * 旧版本 metadata 源配置（应用级）。
 * <p>
 * 默认只预填 GitHub；用户可以删除、修改或添加任意 HTTP / 本地目录源。
 *
 * @version 5.0.0
 */
@Service(Service.Level.APP)
@State(name = "EditStartersSettings",
        storages = @Storage(value = "editstarters.xml", roamingType = RoamingType.DISABLED))
public final class OHubSettings implements PersistentStateComponent<OHubSettings.State> {

    public static class SourceState {
        private String id;
        private String name;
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
        private boolean initialized;

        public List<SourceState> getSources() {
            return sources;
        }

        public void setSources(List<SourceState> sources) {
            this.sources = sources == null ? new ArrayList<>() : sources;
        }

        public boolean isInitialized() {
            return initialized;
        }

        public void setInitialized(boolean initialized) {
            this.initialized = initialized;
        }
    }

    private State state = new State();

    public static OHubSettings getInstance() {
        return ApplicationManager.getApplication().getService(OHubSettings.class);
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
    }

    public void restoreDefaults() {
        setSources(List.of(OHubSource.defaultGithub()));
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
            sources.add(new OHubSource(source.getId(), source.getName(), source.getLocation(), source.isEnabled()));
        }
        return sources;
    }

    private static List<SourceState> toStates(List<OHubSource> sources) {
        List<SourceState> states = new ArrayList<>();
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
