package io.github.hdzitao.editstarters.startspringio.metadata;

import com.google.gson.annotations.SerializedName;

/**
 * configuration.env.repositories
 *
 * @version 5.0.0
 */
public class MetadataRepository {
    private String name;
    private String url;

    @SerializedName(value = "snapshotEnabled", alternate = "snapshotsEnabled")
    private boolean snapshotEnabled = false;
    private boolean releasesEnabled;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public boolean isSnapshotEnabled() {
        return snapshotEnabled;
    }

    public void setSnapshotEnabled(boolean snapshotEnabled) {
        this.snapshotEnabled = snapshotEnabled;
    }

    public boolean isReleasesEnabled() {
        return releasesEnabled;
    }

    public void setReleasesEnabled(boolean releasesEnabled) {
        this.releasesEnabled = releasesEnabled;
    }
}
