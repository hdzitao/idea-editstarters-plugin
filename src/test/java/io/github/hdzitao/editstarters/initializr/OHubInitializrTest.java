package io.github.hdzitao.editstarters.initializr;

import com.google.gson.Gson;
import io.github.hdzitao.editstarters.ohub.OHubRepository;
import io.github.hdzitao.editstarters.ohub.OHubVersionEntry;
import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import io.github.hdzitao.editstarters.ohub.metadata.OHubMetaData;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class OHubInitializrTest {
    private static final String CONFIG_JSON = """
            {
              "dependencies": {
                "content": [
                  {
                    "name": "Web",
                    "content": [
                      {"id": "web", "name": "Spring Web", "groupId": "org.springframework.boot",
                       "artifactId": "spring-boot-starter-web"}
                    ]
                  }
                ]
              }
            }
            """;

    private static final MetadataConfig CONFIG = new Gson().fromJson(CONFIG_JSON, MetadataConfig.class);

    @Test
    public void usesMatchingCustomEntry() throws Exception {
        OHubVersionEntry entry = new OHubVersionEntry("id", "My Boot", "[3.0.0,4.0.0)",
                "https://example.com/metadata.json", false, true);

        InitializrResult result = new OHubInitializr(new StubRepository())
                .initialize(request("https://official/base", entry));

        assertNotNull(result);
        assertEquals("My Boot", result.getOHubName());
        assertEquals(1, result.getSpringBoot().getModules().size());
    }

    @Test
    public void officialEntryResolvesAgainstOhubUrl() throws Exception {
        OHubVersionEntry entry = new OHubVersionEntry("id", "Official", "3.1.0",
                "metadata_config_3_1_0.json", true, true);
        StubRepository repository = new StubRepository();

        InitializrResult result = new OHubInitializr(repository)
                .initialize(request("https://official/base/", entry));

        assertNotNull(result);
        assertEquals("https://official/base/metadata_config_3_1_0.json", repository.lastConfigLocation);
    }

    @Test
    public void fallsBackToMapWhenNoOfficialEntries() throws Exception {
        OHubVersionEntry nonMatching = new OHubVersionEntry("id", "Old", "[2.0.0,3.0.0)",
                "https://example.com/old.json", false, true);
        StubRepository repository = new StubRepository();

        InitializrResult result = new OHubInitializr(repository)
                .initialize(request("https://official/base", nonMatching));

        assertNotNull(result);
        assertEquals("OHub", result.getOHubName());
        assertEquals("https://official/base/metadata_map.json", repository.lastMapLocation);
    }

    @Test
    public void doesNotLoadMapWhenOfficialEntryMatches() throws Exception {
        OHubVersionEntry entry = new OHubVersionEntry("id", "Official", "3.1.0",
                "metadata_config_3_1_0.json", true, true);
        StubRepository repository = new StubRepository();

        new OHubInitializr(repository).initialize(request("https://official/base", entry));

        assertNull(repository.lastMapLocation);
    }

    @Test
    public void returnsNullWhenNothingMatches() throws Exception {
        OHubVersionEntry entry = new OHubVersionEntry("id", "Old", "[2.0.0,3.0.0)",
                "https://example.com/old.json", false, true);

        assertNull(new OHubInitializr(new StubRepository()).initialize(request("", entry)));
    }

    private static InitializrRequest request(String ohubUrl, OHubVersionEntry... entries) {
        InitializrRequest request = new InitializrRequest();
        request.setVersion(Versions.parse("3.1.0"));
        request.setOhubUrl(ohubUrl);
        request.setOhubVersions(List.of(entries));
        return request;
    }

    private static class StubRepository implements OHubRepository {
        String lastMapLocation;
        String lastConfigLocation;

        @Override
        public OHubBootVersion loadMap(String location) throws IOException {
            lastMapLocation = location;
            OHubMetaData entry = new OHubMetaData();
            entry.setVersionRange("3.1.0");
            entry.setMetadataConfig("metadata_config_3_1_0.json");
            entry.setEnable(true);

            OHubBootVersion map = new OHubBootVersion();
            map.setMasterEnable(true);
            map.setMetaDataList(List.of(entry));
            return map;
        }

        @Override
        public MetadataConfig loadConfig(String location) throws IOException {
            lastConfigLocation = location;
            return CONFIG;
        }
    }
}
