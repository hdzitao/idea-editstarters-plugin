package io.github.hdzitao.editstarters.startspringio.metadata;

import java.util.List;

/**
 * dependencies.content.content
 *
 * @version 5.0.0
 */
public class MetadataDependency {
    private String id;
    private String name;
    private String description;
    private List<MetadataLink> links;

    private String groupId;
    private String artifactId;
    private String version;
    private String scope;

    private String compatibilityRange;
    private String bom;
    private String repository;
    private List<MetadataDependency> mappings;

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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<MetadataLink> getLinks() {
        return links;
    }

    public void setLinks(List<MetadataLink> links) {
        this.links = links;
    }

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

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }

    public String getCompatibilityRange() {
        return compatibilityRange;
    }

    public void setCompatibilityRange(String compatibilityRange) {
        this.compatibilityRange = compatibilityRange;
    }

    public String getBom() {
        return bom;
    }

    public void setBom(String bom) {
        this.bom = bom;
    }

    public String getRepository() {
        return repository;
    }

    public void setRepository(String repository) {
        this.repository = repository;
    }

    public List<MetadataDependency> getMappings() {
        return mappings;
    }

    public void setMappings(List<MetadataDependency> mappings) {
        this.mappings = mappings;
    }
}
