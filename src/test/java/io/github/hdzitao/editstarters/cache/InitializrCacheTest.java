package io.github.hdzitao.editstarters.cache;

import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class InitializrCacheTest {
    private final InitializrCache cache = new InitializrCache();
    private final SpringBoot springBoot = new SpringBoot(Versions.parse("3.1.0"), Collections.emptyList());

    @Test
    public void genericEntryMatchesAnyOHub() {
        cache.put("https://start.spring.io/", "3.1.0", null, springBoot);

        assertNotNull(cache.get("https://start.spring.io/", "3.1.0", "GitHub"));
        assertNotNull(cache.get("https://start.spring.io/", "3.1.0", "Gitee"));
    }

    @Test
    public void oHubEntryOnlyMatchesSameOHub() {
        cache.put("https://start.spring.io/", "3.1.0", "GitHub", springBoot);

        assertNotNull(cache.get("https://start.spring.io/", "3.1.0", "GitHub"));
        assertNull(cache.get("https://start.spring.io/", "3.1.0", "Gitee"));
        assertNull(cache.get("https://start.spring.io/", "3.1.0", null));
    }

    @Test
    public void mismatchedUrlOrVersionMisses() {
        cache.put("https://start.spring.io/", "3.1.0", null, springBoot);

        assertNull(cache.get("https://start.spring.io/", "3.2.0", null));
        assertNull(cache.get("https://other/", "3.1.0", null));
    }

    @Test
    public void emptyCacheMisses() {
        assertNull(cache.get("https://start.spring.io/", "3.1.0", null));
    }
}
