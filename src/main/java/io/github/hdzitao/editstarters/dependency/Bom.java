package io.github.hdzitao.editstarters.dependency;

/**
 * bom
 *
 * @version 5.0.0
 */
public class Bom extends Coordinates {
    public Bom() {
    }

    public Bom(String groupId, String artifactId, String version) {
        this.groupId = groupId;
        this.artifactId = artifactId;
        this.version = version;
    }

    public Bom(String groupId, String artifactId) {
        this(groupId, artifactId, null);
    }
}
