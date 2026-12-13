package io.github.hdzitao.editstarters.ohub;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class OHubUrlTest {
    private static final class TestOHub extends OHub {
        @Override
        protected String basePath() {
            return "https://example.com/base";
        }

        @Override
        public String getName() {
            return "Test";
        }
    }

    private final OHub oHub = new TestOHub();

    @Test
    public void joinsMapUrlWithoutDoubleSlash() {
        assertEquals("https://example.com/base/metadata_map.json", oHub.getMetadataMapUrl());
    }

    @Test
    public void joinsMetadataUrl() {
        assertEquals("https://example.com/base/metadata_config_3_1_0.json",
                oHub.getMetadataUrl("metadata_config_3_1_0.json"));
    }

    @Test
    public void rejectsTraversalAndAbsolutePaths() {
        assertThrows(IllegalArgumentException.class, () -> oHub.getMetadataUrl("../secret.json"));
        assertThrows(IllegalArgumentException.class, () -> oHub.getMetadataUrl("/etc/passwd"));
        assertThrows(IllegalArgumentException.class, () -> oHub.getMetadataUrl("a/b.json"));
        assertThrows(IllegalArgumentException.class, () -> oHub.getMetadataUrl(""));
        assertThrows(IllegalArgumentException.class, () -> oHub.getMetadataUrl(null));
    }
}
