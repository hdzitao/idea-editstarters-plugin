package io.github.hdzitao.editstarters.startspringio;

import com.google.gson.Gson;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.springboot.Starter;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class MetadataMapperTest {
    private static final String JSON = """
            {
              "configuration": {
                "env": {
                  "boms": {
                    "spring-boot-dependencies": {
                      "groupId": "org.springframework.boot",
                      "artifactId": "spring-boot-dependencies",
                      "version": "3.1.0",
                      "repositories": ["spring-milestones"]
                    }
                  },
                  "repositories": {
                    "spring-milestones": {
                      "name": "Spring Milestones",
                      "url": "https://repo.spring.io/milestone",
                      "snapshotEnabled": false
                    }
                  }
                }
              },
              "dependencies": {
                "content": [
                  {
                    "name": "Web",
                    "content": [
                      {
                        "id": "web",
                        "name": "Spring Web",
                        "groupId": "org.springframework.boot",
                        "artifactId": "spring-boot-starter-web",
                        "bom": "spring-boot-dependencies"
                      },
                      {
                        "id": "old",
                        "name": "Old",
                        "groupId": "org.springframework.boot",
                        "artifactId": "old",
                        "compatibilityRange": "[1.0.0,2.0.0)"
                      },
                      {
                        "id": "mapped",
                        "name": "Mapped",
                        "mappings": [
                          {
                            "compatibilityRange": "3.0.0",
                            "groupId": "org.springframework.boot",
                            "artifactId": "mapped-artifact"
                          }
                        ]
                      }
                    ]
                  }
                ]
              }
            }
            """;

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
        MetadataConfig config = new Gson().fromJson("""
                {
                  "dependencies": {
                    "content": [
                      {"name": "Empty", "content": []},
                      {"name": "NoCoordinates", "content": [{"name": "X"}]}
                    ]
                  }
                }
                """, MetadataConfig.class);

        SpringBoot springBoot = new MetadataMapper(Versions.parse("3.1.0")).map(config);

        assertEquals(0, springBoot.getModules().size());
    }

    @Test
    public void mapsLinksAndResolvesBootVersionTemplate() {
        MetadataConfig config = new Gson().fromJson("""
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
                            "artifactId": "spring-boot-starter-web",
                            "links": [
                              {
                                "rel": "guide",
                                "href": "https://spring.io/guides/gs/rest-service/",
                                "description": "Building a RESTful Web Service"
                              },
                              {
                                "rel": "reference",
                                "href": "https://docs.spring.io/spring-boot/{bootVersion}/reference/web/servlet.html"
                              }
                            ]
                          }
                        ]
                      }
                    ]
                  }
                }
                """, MetadataConfig.class);

        SpringBoot springBoot = new MetadataMapper(Versions.parse("3.1.0")).map(config);
        Starter web = springBoot.getModules().get(0).getValues().get(0);

        assertEquals(2, web.getLinks().size());
        assertEquals("https://spring.io/guides/gs/rest-service/", web.getLinks().get(0).getHref());
        assertEquals("Building a RESTful Web Service", web.getLinks().get(0).getDescription());
        assertEquals("https://docs.spring.io/spring-boot/3.1.0/reference/web/servlet.html",
                web.getLinks().get(1).getHref());
    }

    @Test
    public void mapsImplicitSpringBootStarterCoordinates() {
        MetadataConfig config = new Gson().fromJson("""
                {
                  "dependencies": {
                    "content": [
                      {"name": "Web", "content": [{"id": "web", "name": "Spring Web"}]}
                    ]
                  }
                }
                """, MetadataConfig.class);

        SpringBoot springBoot = new MetadataMapper(Versions.parse("3.4.0")).map(config);
        Starter web = springBoot.getModules().get(0).getValues().get(0);

        assertEquals("org.springframework.boot", web.getGroupId());
        assertEquals("spring-boot-starter-web", web.getArtifactId());
    }

    @Test
    public void dropsDependenciesWithPartialCoordinates() {
        MetadataConfig config = new Gson().fromJson("""
                {
                  "dependencies": {
                    "content": [
                      {"name": "Broken", "content": [{"id": "broken", "name": "Broken",
                       "groupId": "org.springframework.boot"}]}
                    ]
                  }
                }
                """, MetadataConfig.class);

        SpringBoot springBoot = new MetadataMapper(Versions.parse("3.4.0")).map(config);

        assertEquals(0, springBoot.getModules().size());
    }

    @Test
    public void mapsAdditionalBomsReferencedBySelectedBom() {
        MetadataConfig config = new Gson().fromJson("""
                {
                  "configuration": {
                    "env": {
                      "boms": {
                        "composite": {
                          "groupId": "com.example",
                          "artifactId": "composite-bom",
                          "additionalBoms": ["base"],
                          "mappings": [{"compatibilityRange": "3.0.0", "version": "1.0.0"}]
                        },
                        "base": {
                          "groupId": "com.example",
                          "artifactId": "base-bom",
                          "version": "2.0.0"
                        }
                      }
                    }
                  },
                  "dependencies": {
                    "content": [
                      {"name": "Web", "content": [{
                        "id": "web", "name": "Spring Web",
                        "groupId": "org.springframework.boot",
                        "artifactId": "spring-boot-starter-web", "bom": "composite"
                      }]}
                    ]
                  }
                }
                """, MetadataConfig.class);

        SpringBoot springBoot = new MetadataMapper(Versions.parse("3.4.0")).map(config);
        Starter web = springBoot.getModules().get(0).getValues().get(0);

        assertEquals(2, web.getBoms().size());
        assertEquals("com.example:composite-bom", web.getBoms().get(0).point());
        assertEquals("1.0.0", web.getBoms().get(0).getVersion());
        assertEquals("com.example:base-bom", web.getBoms().get(1).point());
        assertEquals("2.0.0", web.getBoms().get(1).getVersion());
    }
}
