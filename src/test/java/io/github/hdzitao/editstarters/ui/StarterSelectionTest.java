package io.github.hdzitao.editstarters.ui;

import io.github.hdzitao.editstarters.springboot.Starter;
import org.junit.Test;

import java.util.List;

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

        StarterSelection selection = new StarterSelection(List.of(web, jpa));
        selection.add(security);
        selection.remove(jpa);

        assertEquals(List.of(security), List.copyOf(selection.additions()));
        assertEquals(List.of(jpa), List.copyOf(selection.removals()));
    }

    @Test
    public void reAddingExistingStarterIsNotAnAddition() {
        Starter web = starter("web");
        StarterSelection selection = new StarterSelection(List.of(web));

        selection.remove(web);
        selection.add(web);

        assertTrue(selection.additions().isEmpty());
        assertTrue(selection.removals().isEmpty());
    }

    @Test
    public void selectionUsesCoordinatesWhenIdIsMissing() {
        Starter first = starter("web");
        Starter second = starter("web");

        StarterSelection selection = new StarterSelection(List.of(first));
        assertTrue(selection.isSelected(second));

        selection.remove(second);
        assertEquals(1, selection.removals().size());
    }
}
