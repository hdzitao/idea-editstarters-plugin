package io.github.hdzitao.editstarters.metadata.github;

import org.junit.Test;

import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class MetadataDiscovererTest {
    private static final String RELEASE = "{\n"
            + "  \"tag_name\": \"v3.5.0\",\n"
            + "  \"draft\": false,\n"
            + "  \"prerelease\": false,\n"
            + "  \"published_at\": \"2025-05-22T22:09:11Z\"\n"
            + "}";

    private static final String COMMITS = "[\n"
            + "  {\n"
            + "    \"sha\": \"newer\",\n"
            + "    \"commit\": {\"author\": {\"date\": \"2026-01-10T00:00:00Z\"}}\n"
            + "  },\n"
            + "  {\n"
            + "    \"sha\": \"older\",\n"
            + "    \"commit\": {\"author\": {\"date\": \"2025-08-01T00:00:00Z\"}}\n"
            + "  }\n"
            + "]";

    private static final String NEWER_YAML = "initializr:\n"
            + "  dependencies:\n"
            + "    - name: Web\n"
            + "      content:\n"
            + "        - name: Spring Web\n"
            + "          id: web\n"
            + "          group-id: org.springframework.boot\n"
            + "          artifact-id: spring-boot-starter-web\n"
            + "          compatibility-range: \"[4.0.0,5.0.0)\"\n";

    private static final String OLDER_YAML = "initializr:\n"
            + "  dependencies:\n"
            + "    - name: Web\n"
            + "      content:\n"
            + "        - name: Spring Web\n"
            + "          id: web\n"
            + "          group-id: org.springframework.boot\n"
            + "          artifact-id: spring-boot-starter-web\n"
            + "          compatibility-range: \"[3.0.0,4.0.0)\"\n";

    @Test
    public void picksNewestCommitThatStillCoversVersion() throws Exception {
        GitHubApi api = url -> {
            if (url.contains("/releases/tags/v3.5.0")) {
                return RELEASE;
            }
            if (url.contains("/commits?")) {
                return COMMITS;
            }
            if (url.contains("/newer/")) {
                return NEWER_YAML;
            }
            if (url.contains("/older/")) {
                return OLDER_YAML;
            }
            throw new IOException("Unexpected URL: " + url);
        };

        MetadataDiscoverer.DiscoveredMetadata found = new MetadataDiscoverer(api).discover("3.5");

        assertEquals("older", found.commitSha());
        assertEquals(1, found.applicableCount());
    }

    @Test
    public void fallsBackToLegacyReleaseTag() throws Exception {
        GitHubApi api = url -> {
            if (url.endsWith("/v3.5.0")) {
                throw new IOException("HTTP 404");
            }
            if (url.endsWith("/v3.5.0.RELEASE")) {
                return RELEASE;
            }
            if (url.contains("/commits?")) {
                return COMMITS;
            }
            if (url.contains("/older/")) {
                return OLDER_YAML;
            }
            if (url.contains("/newer/")) {
                return NEWER_YAML;
            }
            throw new IOException("Unexpected URL: " + url);
        };

        assertEquals("older", new MetadataDiscoverer(api).discover("3.5").commitSha());
    }

    @Test
    public void failsWhenNoCommitCoversVersion() {
        GitHubApi api = url -> {
            if (url.contains("/releases/tags/v3.5.0")) {
                return RELEASE;
            }
            if (url.contains("/commits?")) {
                return COMMITS;
            }
            return NEWER_YAML;
        };

        assertThrows(IOException.class, () -> new MetadataDiscoverer(api).discover("3.5"));
    }
}
