package io.github.hdzitao.editstarters.initializr;

import com.intellij.openapi.project.Project;
import io.github.hdzitao.editstarters.buildsystem.BuildSystem;
import io.github.hdzitao.editstarters.ohub.CustomVersion;
import io.github.hdzitao.editstarters.ohub.OHubSource;
import io.github.hdzitao.editstarters.version.Version;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Initializr参数
 *
 * @version 5.0.0
 */
public class InitializrRequest {
    /**
     * 项目
     */
    private Project project;

    /**
     * 构建系统
     */
    private BuildSystem buildSystem;

    /**
     * start.spring.io 地址
     */
    private String url;

    /**
     * spring boot 版本
     */
    private Version version;

    /**
     * 启用缓存
     */
    private boolean enableCache = true;

    /**
     * 支持的旧版本源
     */
    private List<OHubSource> supportedOHubs = Collections.emptyList();

    /**
     * 选中的旧版本源 id；null 表示 Auto（按顺序尝试所有启用源）
     */
    private String selectedOHubId;

    /**
     * 用户自定义版本
     */
    private List<CustomVersion> customVersions = Collections.emptyList();

    public Project getProject() {
        return project;
    }

    public void setProject(Project project) {
        this.project = project;
    }

    public BuildSystem getBuildSystem() {
        return buildSystem;
    }

    public void setBuildSystem(BuildSystem buildSystem) {
        this.buildSystem = buildSystem;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public Version getVersion() {
        return version;
    }

    public void setVersion(Version version) {
        this.version = version;
    }

    public boolean isEnableCache() {
        return enableCache;
    }

    public void setEnableCache(boolean enableCache) {
        this.enableCache = enableCache;
    }

    public List<OHubSource> getSupportedOHubs() {
        return supportedOHubs;
    }

    public void setSupportedOHubs(List<OHubSource> supportedOHubs) {
        this.supportedOHubs = supportedOHubs == null ? Collections.emptyList() : supportedOHubs;
    }

    public String getSelectedOHubId() {
        return selectedOHubId;
    }

    public void setSelectedOHubId(String selectedOHubId) {
        this.selectedOHubId = selectedOHubId;
    }

    public List<CustomVersion> getCustomVersions() {
        return customVersions;
    }

    public void setCustomVersions(List<CustomVersion> customVersions) {
        this.customVersions = customVersions == null ? Collections.emptyList() : customVersions;
    }

    /**
     * 当前选中的源；Auto 或未找到时返回 null
     */
    public @Nullable OHubSource getSelectedOHub() {
        if (selectedOHubId == null) {
            return null;
        }
        for (OHubSource source : supportedOHubs) {
            if (source != null && Objects.equals(source.id(), selectedOHubId)) {
                return source;
            }
        }
        return null;
    }

    /**
     * 本次实际要尝试的源
     */
    public List<OHubSource> getOHubCandidates() {
        if (selectedOHubId == null) {
            return supportedOHubs.stream().filter(OHubSource::enabled).toList();
        }

        OHubSource selected = getSelectedOHub();
        if (selected == null || !selected.enabled()) {
            return Collections.emptyList();
        }
        return List.of(selected);
    }
}
