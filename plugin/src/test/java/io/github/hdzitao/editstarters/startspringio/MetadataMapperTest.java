package io.github.hdzitao.editstarters.startspringio;

import com.google.gson.Gson;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.springboot.Starter;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class MetadataMapperTest {
    private static final String JSON = "{\n"
            + "  \"configuration\": {\n"
            + "    \"env\": {\n"
            + "      \"boms\": {\n"
            + "        \"spring-boot-dependencies\": {\n"
            + "          \"groupId\": \"org.springframework.boot\",\n"
            + "          \"artifactId\": \"spring-boot-dependencies\",\n"
            + "          \"version\": \"3.1.0\",\n"
            + "          \"repositories\": [\"spring-milestones\"]\n"
            + "        }\n"
            + "      },\n"
            + "      \"repositories\": {\n"
            + "        \"spring-milestones\": {\n"
            + "          \"name\": \"Spring Milestones\",\n"
            + "          \"url\": \"https://repo.spring.io/milestone\",\n"
            + "          \"snapshotEnabled\": false\n"
            + "        }\n"
            + "      }\n"
            + "    }\n"
            + "  },\n"
            + "  \"dependencies\": {\n"
            + "    \"content\": [\n"
            + "      {\n"
            + "        \"name\": \"Web\",\n"
            + "        \"content\": [\n"
            + "          {\n"
            + "            \"id\": \"web\",\n"
            + "            \"name\": \"Spring Web\",\n"
            + "            \"groupId\": \"org.springframework.boot\",\n"
            + "            \"artifactId\": \"spring-boot-starter-web\",\n"
            + "            \"bom\": \"spring-boot-dependencies\"\n"
            + "          },\n"
            + "          {\n"
            + "            \"id\": \"old\",\n"
            + "            \"name\": \"Old\",\n"
            + "            \"groupId\": \"org.springframework.boot\",\n"
            + "            \"artifactId\": \"old\",\n"
            + "            \"compatibilityRange\": \"[1.0.0,2.0.0)\"\n"
            + "          },\n"
            + "          {\n"
            + "            \"id\": \"mapped\",\n"
            + "            \"name\": \"Mapped\",\n"
            + "            \"mappings\": [\n"
            + "              {\n"
            + "                \"compatibilityRange\": \"3.0.0\",\n"
            + "                \"groupId\": \"org.springframework.boot\",\n"
            + "                \"artifactId\": \"mapped-artifact\"\n"
            + "              }\n"
            + "            ]\n"
            + "          }\n"
            + "        ]\n"
            + "      }\n"
            + "    ]\n"
            + "  }\n"
            + "}";

    @Test
    public void mapsModulesAndFiltersIncompatibleStarters() {
        MetadataConfig config = new Gson().fromJson(JSON, MetadataConfig.class);
        SpringBoot springBoot = new MetadataMapper(Versions.parse("3.1.0")).map(config);

        assertEquals(1, springBoot.getModules().size());
        assertEquals(2, springBoot.getModules().get(0).getValues().size());

        Starter web = springBoot.getModules().get(0).getValues().get(0);
        assertEquals("spring-boot-starter-web", web.getArtifactId());
        assertEquals("3.1.0", web.getBom().getVersion());
        assertEquals("https://repo.spring.io/milestone", web.getRepositories().get(0).getUrl());

        Starter mapped = springBoot.getModules().get(0).getValues().get(1);
        assertEquals("mapped-artifact", mapped.getArtifactId());
    }

    @Test
    public void dropsModulesWithoutStarters() {
        MetadataConfig config = new Gson().fromJson("{\n"
                + "  \"dependencies\": {\n"
                + "    \"content\": [\n"
                + "      {\"name\": \"Empty\", \"content\": []},\n"
                + "      {\"name\": \"NoCoordinates\", \"content\": [{\"name\": \"X\"}]}\n"
                + "    ]\n"
                + "  }\n"
                + "}", MetadataConfig.class);

        SpringBoot springBoot = new MetadataMapper(Versions.parse("3.1.0")).map(config);

        assertEquals(0, springBoot.getModules().size());
    }

    @Test
    public void mapsImplicitSpringBootStarterCoordinates() {
        MetadataConfig config = new Gson().fromJson("{\n"
                + "  \"dependencies\": {\n"
                + "    \"content\": [\n"
                + "      {\"name\": \"Web\", \"content\": [{\"id\": \"web\", \"name\": \"Spring Web\"}]}\n"
                + "    ]\n"
                + "  }\n"
                + "}", MetadataConfig.class);

        SpringBoot springBoot = new MetadataMapper(Versions.parse("3.4.0")).map(config);
        Starter web = springBoot.getModules().get(0).getValues().get(0);

        assertEquals("org.springframework.boot", web.getGroupId());
        assertEquals("spring-boot-starter-web", web.getArtifactId());
    }

    @Test
    public void dropsDependenciesWithPartialCoordinates() {
        MetadataConfig config = new Gson().fromJson("{\n"
                + "  \"dependencies\": {\n"
                + "    \"content\": [\n"
                + "      {\"name\": \"Broken\", \"content\": [{\"id\": \"broken\", \"name\": \"Broken\",\n"
                + "       \"groupId\": \"org.springframework.boot\"}]}\n"
                + "    ]\n"
                + "  }\n"
                + "}", MetadataConfig.class);

        SpringBoot springBoot = new MetadataMapper(Versions.parse("3.4.0")).map(config);

        assertEquals(0, springBoot.getModules().size());
    }

    @Test
    public void mapsLinksAndResolvesBootVersionTemplate() {
        MetadataConfig config = new Gson().fromJson("{\n"
                + "  \"dependencies\": {\n"
                + "    \"content\": [\n"
                + "      {\n"
                + "        \"name\": \"Web\",\n"
                + "        \"content\": [\n"
                + "          {\n"
                + "            \"id\": \"web\",\n"
                + "            \"name\": \"Spring Web\",\n"
                + "            \"groupId\": \"org.springframework.boot\",\n"
                + "            \"artifactId\": \"spring-boot-starter-web\",\n"
                + "            \"links\": [\n"
                + "              {\n"
                + "                \"rel\": \"guide\",\n"
                + "                \"href\": \"https://spring.io/guides/gs/rest-service/\",\n"
                + "                \"description\": \"Building a RESTful Web Service\"\n"
                + "              },\n"
                + "              {\n"
                + "                \"rel\": \"reference\",\n"
                + "                \"href\": \"https://docs.spring.io/spring-boot/{bootVersion}/reference/web/servlet.html\"\n"
                + "              }\n"
                + "            ]\n"
                + "          }\n"
                + "        ]\n"
                + "      }\n"
                + "    ]\n"
                + "  }\n"
                + "}", MetadataConfig.class);

        SpringBoot springBoot = new MetadataMapper(Versions.parse("3.1.0")).map(config);
        Starter web = springBoot.getModules().get(0).getValues().get(0);

        assertEquals(2, web.getLinks().size());
        assertEquals("https://spring.io/guides/gs/rest-service/", web.getLinks().get(0).getHref());
        assertEquals("Building a RESTful Web Service", web.getLinks().get(0).getDescription());
        assertEquals("https://docs.spring.io/spring-boot/3.1.0/reference/web/servlet.html",
                web.getLinks().get(1).getHref());
    }

    @Test
    public void mapsAdditionalBomsReferencedBySelectedBom() {
        MetadataConfig config = new Gson().fromJson("{\n"
                + "  \"configuration\": {\n"
                + "    \"env\": {\n"
                + "      \"boms\": {\n"
                + "        \"composite\": {\n"
                + "          \"groupId\": \"com.example\",\n"
                + "          \"artifactId\": \"composite-bom\",\n"
                + "          \"additionalBoms\": [\"base\"],\n"
                + "          \"mappings\": [{\"compatibilityRange\": \"3.0.0\", \"version\": \"1.0.0\"}]\n"
                + "        },\n"
                + "        \"base\": {\n"
                + "          \"groupId\": \"com.example\",\n"
                + "          \"artifactId\": \"base-bom\",\n"
                + "          \"version\": \"2.0.0\"\n"
                + "        }\n"
                + "      }\n"
                + "    }\n"
                + "  },\n"
                + "  \"dependencies\": {\n"
                + "    \"content\": [\n"
                + "      {\"name\": \"Web\", \"content\": [{\n"
                + "        \"id\": \"web\", \"name\": \"Spring Web\",\n"
                + "        \"groupId\": \"org.springframework.boot\",\n"
                + "        \"artifactId\": \"spring-boot-starter-web\", \"bom\": \"composite\"\n"
                + "      }]}\n"
                + "    ]\n"
                + "  }\n"
                + "}", MetadataConfig.class);

        SpringBoot springBoot = new MetadataMapper(Versions.parse("3.4.0")).map(config);
        Starter web = springBoot.getModules().get(0).getValues().get(0);

        assertEquals(2, web.getBoms().size());
        assertEquals("com.example:composite-bom", web.getBoms().get(0).point());
        assertEquals("1.0.0", web.getBoms().get(0).getVersion());
        assertEquals("com.example:base-bom", web.getBoms().get(1).point());
        assertEquals("2.0.0", web.getBoms().get(1).getVersion());
    }
}
