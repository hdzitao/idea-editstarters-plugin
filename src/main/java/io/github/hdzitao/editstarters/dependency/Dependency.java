package io.github.hdzitao.editstarters.dependency;

/**
 * 依赖
 *
 * @version 5.0.0
 */
public class Dependency extends Coordinates {
    protected String scope;

    public Dependency() {
    }

    public Dependency(String groupId, String artifactId, String version, String scope) {
        this.groupId = groupId;
        this.artifactId = artifactId;
        this.scope = scope;
        this.version = version;
    }

    public Dependency(String groupId, String artifactId, String version) {
        this(groupId, artifactId, version, null);
    }

    public Dependency(String groupId, String artifactId) {
        this(groupId, artifactId, null, null);
    }

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }
}
