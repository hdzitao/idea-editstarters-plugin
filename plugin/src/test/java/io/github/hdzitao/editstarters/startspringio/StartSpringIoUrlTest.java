package io.github.hdzitao.editstarters.startspringio;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class StartSpringIoUrlTest {
    @Test
    public void appendsConfigPath() {
        assertEquals("https://start.spring.io/metadata/config",
                StartSpringIoUrl.metadataConfig("https://start.spring.io"));
    }

    @Test
    public void trimsTrailingSlash() {
        assertEquals("https://start.spring.io/metadata/config",
                StartSpringIoUrl.metadataConfig("https://start.spring.io/"));
    }

    @Test
    public void keepsExistingConfigPath() {
        assertEquals("https://start.spring.io/metadata/config",
                StartSpringIoUrl.metadataConfig("https://start.spring.io/metadata/config"));
    }

    @Test
    public void trimsSurroundingWhitespace() {
        assertEquals("https://start.spring.io/metadata/config",
                StartSpringIoUrl.metadataConfig("  https://start.spring.io/  "));
    }

    @Test
    public void normalizesConfigPathTrailingSlashAndQuery() {
        assertEquals("https://start.spring.io/metadata/config",
                StartSpringIoUrl.metadataConfig("https://start.spring.io/metadata/config/"));
        assertEquals("https://start.spring.io/metadata/config",
                StartSpringIoUrl.metadataConfig("https://start.spring.io/?foo=bar"));
    }
}
