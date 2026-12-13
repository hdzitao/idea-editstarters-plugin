package io.github.hdzitao.editstarters.metadata.github;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.Test;

import static org.junit.Assert.*;

public class YamlConverterTest {
    private static final String YAML = "initializr:\n"
            + "  env:\n"
            + "    boms:\n"
            + "      spring-cloud:\n"
            + "        group-id: org.springframework.cloud\n"
            + "        artifact-id: spring-cloud-dependencies\n"
            + "        version-property: spring-cloud.version\n"
            + "        mappings:\n"
            + "          - compatibility-range: \"[3.1.0,3.2.0)\"\n"
            + "            version: 2022.0.4\n"
            + "            repositories: spring-milestones\n"
            + "  dependencies:\n"
            + "    - name: Web\n"
            + "      content:\n"
            + "        - name: Spring Web\n"
            + "          id: web\n"
            + "          group-id: org.springframework.boot\n"
            + "          artifact-id: spring-boot-starter-web\n"
            + "          links:\n"
            + "            - rel: reference\n"
            + "              href: https://docs.spring.io/spring-boot/{bootVersion}/reference/web.html\n";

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
