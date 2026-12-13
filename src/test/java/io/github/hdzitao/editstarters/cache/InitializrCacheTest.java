package io.github.hdzitao.editstarters.cache;

import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.*;

public class InitializrCacheTest {
    private static final String URL = "https://start.spring.io/";
    private static final String GITHUB_KEY = "github@https://example.com/base";

    private final InitializrCache cache = new InitializrCache();
    private final SpringBoot springBoot = new SpringBoot(Versions.parse("3.1.0"), Collections.emptyList());

    @Test
    public void genericEntryMatchesAnySelection() {
        cache.put(URL, "3.1.0", null, null, null, springBoot);

        assertNotNull(cache.get(URL, "3.1.0", "auto"));
        assertNotNull(cache.get(URL, "3.1.0", GITHUB_KEY));
    }

    @Test
    public void oHubEntryOnlyMatchesSameSelectionKey() {
        cache.put(URL, "3.1.0", GITHUB_KEY, "github", "GitHub", springBoot);

        InitializrCache.CachedMetadata cached = cache.get(URL, "3.1.0", GITHUB_KEY);
        assertNotNull(cached);
        assertEquals("GitHub", cached.oHubName());
        assertEquals("github", cache.getOHubId());

        assertNull(cache.get(URL, "3.1.0", "gitee@https://gitee.com/base"));
        assertNull(cache.get(URL, "3.1.0", "auto"));
    }

    @Test
    public void mismatchedUrlOrVersionMisses() {
        cache.put(URL, "3.1.0", null, null, null, springBoot);

        assertNull(cache.get(URL, "3.2.0", "auto"));
        assertNull(cache.get("https://other/", "3.1.0", "auto"));
    }

    @Test
    public void emptyCacheMisses() {
        assertNull(cache.get(URL, "3.1.0", "auto"));
    }

    @Test
    public void clearRemovesCachedEntry() {
        cache.put(URL, "3.1.0", null, null, null, springBoot);
        assertNotNull(cache.get(URL, "3.1.0", "auto"));

        cache.clear();

        assertNull(cache.get(URL, "3.1.0", "auto"));
    }
}
