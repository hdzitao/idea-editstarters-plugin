package io.github.hdzitao.editstarters.initializr;

import com.google.gson.Gson;
import io.github.hdzitao.editstarters.ohub.CustomVersion;
import io.github.hdzitao.editstarters.ohub.OHubRepository;
import io.github.hdzitao.editstarters.ohub.OHubSource;
import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class CustomVersionInitializrTest {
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
    public void loadsFirstMatchingCustomVersion() throws Exception {
        CustomVersion custom = new CustomVersion("id", "My Boot", "[3.0.0,4.0.0)",
                "https://example.com/metadata.json", true);

        InitializrResult result = new CustomVersionInitializr(repository())
                .initialize(request(custom));

        assertNotNull(result);
        assertEquals("My Boot", result.getOHubName());
        assertEquals(1, result.getSpringBoot().getModules().size());
    }

    @Test
    public void skipsNonMatchingOrDisabledEntries() throws Exception {
        CustomVersion nonMatching = new CustomVersion("a", "Old", "[2.0.0,3.0.0)",
                "https://example.com/a.json", true);
        CustomVersion disabled = new CustomVersion("b", "Disabled", "[3.0.0,4.0.0)",
                "https://example.com/b.json", false);

        assertNull(new CustomVersionInitializr(repository()).initialize(request(nonMatching, disabled)));
    }

    private static InitializrRequest request(CustomVersion... versions) {
        InitializrRequest request = new InitializrRequest();
        request.setVersion(Versions.parse("3.1.0"));
        request.setCustomVersions(List.of(versions));
        return request;
    }

    private static OHubRepository repository() {
        return new OHubRepository() {
            @Override
            public OHubBootVersion loadMap(OHubSource source) {
                throw new UnsupportedOperationException();
            }

            @Override
            public MetadataConfig loadConfig(OHubSource source, String fileName) {
                return CONFIG;
            }

            @Override
            public MetadataConfig loadConfigDirect(String location) {
                return CONFIG;
            }
        };
    }
}
