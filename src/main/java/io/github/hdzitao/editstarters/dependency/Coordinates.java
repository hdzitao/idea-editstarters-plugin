package io.github.hdzitao.editstarters.dependency;

import org.apache.commons.lang3.StringUtils;

/**
 * groupId/artifactId/version 坐标
 *
 * @version 5.0.0
 */
public abstract class Coordinates implements Point {
    protected String groupId;
    protected String artifactId;
    protected String version;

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

    @Override
    public String point() {
        return StringUtils.defaultString(groupId) + ":" + StringUtils.defaultString(artifactId);
    }
}
