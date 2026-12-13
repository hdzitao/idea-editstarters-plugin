package io.github.hdzitao.editstarters.ui;

import io.github.hdzitao.editstarters.springboot.Starter;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class StarterSelectionTest {
    private static Starter starter(String artifactId) {
        Starter starter = new Starter();
        starter.setGroupId("org.springframework.boot");
        starter.setArtifactId(artifactId);
        starter.setName(artifactId);
        return starter;
    }

    @Test
    public void computesAdditionsAndRemovals() {
        Starter web = starter("web");
        Starter jpa = starter("jpa");
        Starter security = starter("security");

        StarterSelection selection = new StarterSelection(Arrays.asList(web, jpa));
        selection.add(security);
        selection.remove(jpa);

        assertEquals(Arrays.asList(security),
                Collections.unmodifiableList(new ArrayList<>(selection.additions())));
        assertEquals(Arrays.asList(jpa),
                Collections.unmodifiableList(new ArrayList<>(selection.removals())));
    }

    @Test
    public void reAddingExistingStarterIsNotAnAddition() {
        Starter web = starter("web");
        StarterSelection selection = new StarterSelection(Arrays.asList(web));

        selection.remove(web);
        selection.add(web);

        assertTrue(selection.additions().isEmpty());
        assertTrue(selection.removals().isEmpty());
    }

    @Test
    public void selectionUsesCoordinatesWhenIdIsMissing() {
        Starter first = starter("web");
        Starter second = starter("web");

        StarterSelection selection = new StarterSelection(Arrays.asList(first));
        assertTrue(selection.isSelected(second));

        selection.remove(second);
        assertEquals(1, selection.removals().size());
    }
}
