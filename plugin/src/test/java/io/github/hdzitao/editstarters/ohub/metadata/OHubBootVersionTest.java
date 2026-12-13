package io.github.hdzitao.editstarters.ohub.metadata;

import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

public class OHubBootVersionTest {
    private static OHubMetaData meta(String versionRange) {
        OHubMetaData metaData = new OHubMetaData();
        metaData.setVersionRange(versionRange);
        metaData.setMetadataConfig(versionRange + ".json");
        metaData.setEnable(true);
        return metaData;
    }

    @Test
    public void returnsFirstEnabledMatchAndSkipsNulls() {
        OHubBootVersion bootVersion = new OHubBootVersion();
        OHubMetaData first = meta("[3.0.0,3.2.x]");
        OHubMetaData second = meta("[3.0.0,4.0.0]");
        bootVersion.setMetaDataList(Arrays.asList(null, first, second));

        assertSame(first, bootVersion.match(Versions.parse("3.1.0")));
    }

    @Test
    public void disabledMatchIsSkipped() {
        OHubBootVersion bootVersion = new OHubBootVersion();
        OHubMetaData disabled = meta("[3.0.0,4.0.0]");
        disabled.setEnable(false);
        bootVersion.setMetaDataList(Collections.singletonList(disabled));

        assertNull(bootVersion.match(Versions.parse("3.1.0")));
    }

    @Test
    public void disabledMasterReturnsNull() {
        OHubBootVersion bootVersion = new OHubBootVersion();
        bootVersion.setMasterEnable(false);
        bootVersion.setMetaDataList(Collections.singletonList(meta("[3.0.0,4.0.0]")));

        assertNull(bootVersion.match(Versions.parse("3.1.0")));
    }

    @Test
    public void nullListReturnsNull() {
        assertNull(new OHubBootVersion().match(Versions.parse("3.1.0")));
    }
}
