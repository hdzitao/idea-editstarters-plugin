package io.github.hdzitao.editstarters.initializr;

import com.intellij.openapi.project.Project;
import io.github.hdzitao.editstarters.buildsystem.BuildSystem;
import io.github.hdzitao.editstarters.ohub.OHubVersionEntry;
import io.github.hdzitao.editstarters.version.Version;

import java.util.Collections;
import java.util.List;

/**
 * Initializr参数
 *
 * @version 5.0.0
 */
public class InitializrRequest {
    private Project project;
    private BuildSystem buildSystem;
    private String url;
    private Version version;
    private boolean enableCache = true;

    /**
     * OHub 基础地址（官方 bootVersion）
     */
    private String ohubUrl;

    /**
     * 统一的 OHub 版本匹配表
     */
    private List<OHubVersionEntry> ohubVersions = Collections.emptyList();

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

    public String getOhubUrl() {
        return ohubUrl;
    }

    public void setOhubUrl(String ohubUrl) {
        this.ohubUrl = ohubUrl;
    }

    public List<OHubVersionEntry> getOhubVersions() {
        return ohubVersions;
    }

    public void setOhubVersions(List<OHubVersionEntry> ohubVersions) {
        this.ohubVersions = ohubVersions == null ? Collections.emptyList() : ohubVersions;
    }
}
