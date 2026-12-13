package io.github.hdzitao.editstarters.ui.settings;

import io.github.hdzitao.editstarters.ohub.OHubSource;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OHubTableModelTest {
    @Test
    public void editsSourcesInPlace() {
        OHubTableModel model = new OHubTableModel();
        model.setSources(List.of(new OHubSource("github", "GitHub", "https://example.com", true)));

        model.setValueAt("Mirror", 0, 0);
        model.setValueAt("D:/metadata/bootVersion", 0, 1);
        model.setValueAt(Boolean.FALSE, 0, 2);

        OHubSource source = model.getSource(0);
        assertEquals("Mirror", source.name());
        assertEquals("D:/metadata/bootVersion", source.location());
        assertFalse(source.enabled());
    }

    @Test
    public void addsRemovesAndMovesRows() {
        OHubTableModel model = new OHubTableModel();
        model.setSources(List.of());

        OHubSource first = new OHubSource("first", "First", "https://first", true);
        OHubSource second = new OHubSource("second", "Second", "https://second", false);
        model.addSource(first);
        model.addSource(second);

        model.move(1, -1);
        assertEquals("second", model.getSource(0).id());
        assertEquals("first", model.getSource(1).id());

        model.removeSource(0);
        assertEquals(1, model.getRowCount());
        assertTrue(model.getSource(0).enabled());
    }
}
