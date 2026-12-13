package io.github.hdzitao.editstarters.initializr;

import com.google.gson.Gson;
import io.github.hdzitao.editstarters.ohub.OHubRepository;
import io.github.hdzitao.editstarters.ohub.OHubSource;
import io.github.hdzitao.editstarters.ohub.OHubVersion;
import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import io.github.hdzitao.editstarters.ohub.metadata.OHubMetaData;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class OHubInitializrTest {
    private static final String CONFIG_JSON = """
            {
              "dependencies": {
                "content": [
                  {
                    "name": "Web",
                    "content": [
                      {
                        "id": "web",
                        "name": "Spring Web",
                        "groupId": "org.springframework.boot",
                        "artifactId": "spring-boot-starter-web"
                      }
                    ]
                  }
                ]
              }
            }
            """;

    private static final MetadataConfig CONFIG = new Gson().fromJson(CONFIG_JSON, MetadataConfig.class);

    @Test
    public void fallsBackToNextSourceWhenFirstFails() throws Exception {
        OHubSource first = new OHubSource("first", "First", "https://first.example.com", true);
        OHubSource second = new OHubSource("second", "Second", "https://second.example.com", true);

        OHubRepository repository = new StubRepository() {
            @Override
            public OHubBootVersion loadMap(OHubSource source) throws IOException {
                if (source == first) {
                    throw new IOException("boom");
                }
                return map("3.1.0", "metadata_config_3_1_0.json");
            }
        };

        InitializrResult result = new OHubInitializr(repository).initialize(request(first, second));

        assertEquals("Second", result.getOHubName());
        assertEquals(1, result.getSpringBoot().getModules().size());
    }

    @Test
    public void throwsAggregatedErrorWhenAllSourcesFail() {
        OHubSource first = new OHubSource("first", "First", "https://first.example.com", true);
        OHubSource second = new OHubSource("second", "Second", "https://second.example.com", true);

        OHubRepository repository = new StubRepository() {
            @Override
            public OHubBootVersion loadMap(OHubSource source) throws IOException {
                throw new IOException(source.name() + " down");
            }
        };

        InitializrException exception = assertThrows(InitializrException.class,
                () -> new OHubInitializr(repository).initialize(request(first, second)));

        assertTrue(exception.getMessage().contains("First"));
        assertTrue(exception.getMessage().contains("Second"));
    }

    @Test
    public void returnsNullWhenNoSourceSupportsVersion() throws Exception {
        OHubSource source = new OHubSource("github", "GitHub", "https://example.com", true);

        OHubRepository repository = new StubRepository() {
            @Override
            public OHubBootVersion loadMap(OHubSource source) {
                return map("[4.0.0,4.1.0)", "metadata_config_4_0_0.json");
            }
        };

        assertNull(new OHubInitializr(repository).initialize(request(source)));
    }

    @Test
    public void onlyTriesSelectedSource() throws Exception {
        OHubSource first = new OHubSource("first", "First", "https://first.example.com", true);
        OHubSource second = new OHubSource("second", "Second", "https://second.example.com", true);

        OHubRepository repository = new StubRepository() {
            @Override
            public OHubBootVersion loadMap(OHubSource source) {
                if (source == first) {
                    throw new AssertionError("should not load first source");
                }
                return map("3.1.0", "metadata_config_3_1_0.json");
            }
        };

        InitializrRequest request = request(first, second);
        request.setSelectedOHubId("second");

        InitializrResult result = new OHubInitializr(repository).initialize(request);

        assertEquals("Second", result.getOHubName());
    }

    @Test
    public void usesSavedVersionsBeforeLoadingMap() throws Exception {
        OHubSource source = new OHubSource("github", "GitHub", "https://example.com", true,
                List.of(new OHubVersion("3.1.0", "metadata_config_3_1_0.json", true)), true, 1L);

        OHubRepository repository = new StubRepository() {
            @Override
            public OHubBootVersion loadMap(OHubSource source) {
                throw new AssertionError("saved versions should avoid loading the map");
            }
        };

        InitializrResult result = new OHubInitializr(repository).initialize(request(source));

        assertEquals("GitHub", result.getOHubName());
        assertEquals(1, result.getSpringBoot().getModules().size());
    }

    @Test
    public void fallsBackToMapWhenSavedVersionsDoNotMatch() throws Exception {
        OHubSource source = new OHubSource("github", "GitHub", "https://example.com", true,
                List.of(new OHubVersion("[4.0.0,5.0.0)", "metadata_config_4_2_0.json", true)), true, 1L);

        InitializrResult result = new OHubInitializr(new StubRepository()).initialize(request(source));

        assertEquals("GitHub", result.getOHubName());
    }

    private static InitializrRequest request(OHubSource... sources) {
        InitializrRequest request = new InitializrRequest();
        request.setVersion(Versions.parse("3.1.0"));
        request.setSupportedOHubs(List.of(sources));
        return request;
    }

    private static OHubBootVersion map(String range, String file) {
        OHubMetaData metaData = new OHubMetaData();
        metaData.setVersionRange(range);
        metaData.setMetadataConfig(file);
        metaData.setEnable(true);

        OHubBootVersion map = new OHubBootVersion();
        map.setMasterEnable(true);
        map.setMetaDataList(List.of(metaData));
        return map;
    }

    private static class StubRepository implements OHubRepository {
        @Override
        public OHubBootVersion loadMap(OHubSource source) throws IOException {
            return map("3.1.0", "metadata_config_3_1_0.json");
        }

        @Override
        public MetadataConfig loadConfig(OHubSource source, String fileName) {
            return CONFIG;
        }
    }
}
