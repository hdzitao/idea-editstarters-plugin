package io.github.hdzitao.editstarters.ui;

import io.github.hdzitao.editstarters.springboot.Starter;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class StarterSearchTest {
    private static Starter starter(String groupId, String artifactId, String name) {
        Starter starter = new Starter();
        starter.setGroupId(groupId);
        starter.setArtifactId(artifactId);
        starter.setName(name);
        return starter;
    }

    @Test
    public void matchesGroupArtifactAndName() {
        Starter web = starter("org.springframework.boot", "spring-boot-starter-web", "Spring Web");
        Starter jpa = starter("org.springframework.boot", "spring-boot-starter-data-jpa", "Spring Data JPA");
        List<Starter> starters = Arrays.asList(web, jpa);

        assertEquals(Arrays.asList(web), StarterSearch.filter(starters, "WEb"));
        assertEquals(Arrays.asList(jpa), StarterSearch.filter(starters, "data-jpa"));
        assertEquals(Arrays.asList(jpa), StarterSearch.filter(starters, "spring data"));
    }

    @Test
    public void blankKeywordReturnsAll() {
        Starter web = starter("g", "a", "A");
        assertEquals(1, StarterSearch.filter(Arrays.asList(web), " ").size());
    }

    @Test
    public void missingFieldsDoNotBreakSearch() {
        Starter starter = new Starter();
        starter.setArtifactId("demo");

        assertEquals(1, StarterSearch.filter(Arrays.asList(starter), "demo").size());
        assertEquals(0, StarterSearch.filter(Arrays.asList(starter), "web").size());
    }
}
