package io.github.hdzitao.editstarters.metadata;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * metadata_map.json
 *
 * @version 5.0.0
 */
public class MetadataMap {
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    private int schemaVersion = 2;
    private boolean masterEnable = true;
    private List<Entry> metaDataList = new ArrayList<>();

    public static class Entry {
        private String versionRange;
        private String metadataConfig;
        private boolean enable = true;
        private String sha256;

        public String getVersionRange() {
            return versionRange;
        }

        public void setVersionRange(String versionRange) {
            this.versionRange = versionRange;
        }

        public String getMetadataConfig() {
            return metadataConfig;
        }

        public void setMetadataConfig(String metadataConfig) {
            this.metadataConfig = metadataConfig;
        }

        public boolean isEnable() {
            return enable;
        }

        public void setEnable(boolean enable) {
            this.enable = enable;
        }

        public String getSha256() {
            return sha256;
        }

        public void setSha256(String sha256) {
            this.sha256 = sha256;
        }
    }

    public static MetadataMap read(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            return new MetadataMap();
        }
        String json = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        MetadataMap map = GSON.fromJson(json, MetadataMap.class);
        return map == null ? new MetadataMap() : map;
    }

    public void write(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        Files.write(file, (GSON.toJson(this) + "\n").getBytes(StandardCharsets.UTF_8));
    }

    public void upsert(String versionRange, String metadataConfig, String sha256) {
        for (Entry entry : metaDataList) {
            if (versionRange.equals(entry.getVersionRange())) {
                entry.setMetadataConfig(metadataConfig);
                entry.setEnable(true);
                entry.setSha256(sha256);
                return;
            }
        }

        Entry entry = new Entry();
        entry.setVersionRange(versionRange);
        entry.setMetadataConfig(metadataConfig);
        entry.setEnable(true);
        entry.setSha256(sha256);
        metaDataList.add(entry);
    }

    public int getSchemaVersion() {
        return schemaVersion;
    }

    public void setSchemaVersion(int schemaVersion) {
        this.schemaVersion = schemaVersion;
    }

    public boolean isMasterEnable() {
        return masterEnable;
    }

    public void setMasterEnable(boolean masterEnable) {
        this.masterEnable = masterEnable;
    }

    public List<Entry> getMetaDataList() {
        return metaDataList;
    }

    public void setMetaDataList(List<Entry> metaDataList) {
        this.metaDataList = metaDataList == null ? new ArrayList<>() : metaDataList;
    }

    public static Gson gson() {
        return GSON;
    }
}
