package io.github.hdzitao.editstarters.metadata;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class YamlConverterTest {
    private static final String YAML = """
            initializr:
              env:
                boms:
                  spring-cloud:
                    group-id: org.springframework.cloud
                    artifact-id: spring-cloud-dependencies
                    version-property: spring-cloud.version
                    mappings:
                      - compatibility-range: "[3.1.0,3.2.0)"
                        version: 2022.0.4
                        repositories: spring-milestones
              dependencies:
                - name: Web
                  content:
                    - name: Spring Web
                      id: web
                      group-id: org.springframework.boot
                      artifact-id: spring-boot-starter-web
                      links:
                        - rel: reference
                          href: https://docs.spring.io/spring-boot/{bootVersion}/reference/web.html
            """;

    @Test
    public void convertsYamlToPluginConfigJson() {
        JsonObject root = JsonParser.parseString(YamlConverter.convert(YAML)).getAsJsonObject();

        JsonObject env = root.getAsJsonObject("configuration").getAsJsonObject("env");
        JsonObject bom = env.getAsJsonObject("boms").getAsJsonObject("spring-cloud");
        assertEquals("org.springframework.cloud", bom.get("groupId").getAsString());
        assertEquals("spring-cloud-dependencies", bom.get("artifactId").getAsString());
        assertEquals("spring-cloud.version", bom.get("versionProperty").getAsString());
        assertEquals("2022.0.4", bom.getAsJsonArray("mappings").get(0).getAsJsonObject()
                .get("version").getAsString());
        assertEquals("spring-milestones", bom.getAsJsonArray("mappings").get(0).getAsJsonObject()
                .getAsJsonArray("repositories").get(0).getAsString());

        JsonObject dependency = root.getAsJsonObject("dependencies").getAsJsonArray("content")
                .get(0).getAsJsonObject().getAsJsonArray("content")
                .get(0).getAsJsonObject();
        assertEquals("org.springframework.boot", dependency.get("groupId").getAsString());
        assertEquals("spring-boot-starter-web", dependency.get("artifactId").getAsString());
        assertTrue(dependency.getAsJsonArray("links").get(0).getAsJsonObject()
                .get("href").getAsString().contains("{bootVersion}"));
    }

    @Test
    public void removesKebabCaseKeys() {
        String json = YamlConverter.convert(YAML);

        assertFalse(json.contains("group-id"));
        assertFalse(json.contains("artifact-id"));
        assertFalse(json.contains("compatibility-range"));
        assertFalse(json.contains("version-property"));
    }
}
