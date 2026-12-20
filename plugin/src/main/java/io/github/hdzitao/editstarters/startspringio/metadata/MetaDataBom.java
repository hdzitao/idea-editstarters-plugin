package io.github.hdzitao.editstarters.startspringio.metadata;

import java.util.List;

/**
 * configuration.env.boms
 *
 * @version 5.0.0
 */
public class MetaDataBom {
    private String groupId;
    private String artifactId;
    private String version;

    private List<String> repositories;
    private List<String> additionalBoms;
    private List<MetaDataBom> mappings;
    // mapping 字段
    private String compatibilityRange;

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public String getArtifactId() {
        return artifactId;
    }

    public void setArtifactId(String artifactId) {
        this.artifactId = artifactId;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public List<String> getRepositories() {
        return repositories;
    }

    public void setRepositories(List<String> repositories) {
        this.repositories = repositories;
    }

    public List<String> getAdditionalBoms() {
        return additionalBoms;
    }

    public void setAdditionalBoms(List<String> additionalBoms) {
        this.additionalBoms = additionalBoms;
    }

    public List<MetaDataBom> getMappings() {
        return mappings;
    }

    public void setMappings(List<MetaDataBom> mappings) {
        this.mappings = mappings;
    }

    public String getCompatibilityRange() {
        return compatibilityRange;
    }

    public void setCompatibilityRange(String compatibilityRange) {
        this.compatibilityRange = compatibilityRange;
    }
}
