package io.github.hdzitao.editstarters.ui.settings;

import io.github.hdzitao.editstarters.ohub.OHubSource;
import io.github.hdzitao.editstarters.ohub.OHubVersion;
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
    public void locationEditClearsLoadedVersions() {
        OHubTableModel model = new OHubTableModel();
        model.setSources(List.of(new OHubSource("id", "Source", "https://example.com", true)));
        model.updateVersions(0, List.of(new OHubVersion("[3.5.0,3.6.0)", "f.json", true)), true, 1L);
        assertEquals(1, model.getSource(0).versions().size());

        model.setValueAt("D:/metadata", 0, 1);

        assertTrue(model.getSource(0).versions().isEmpty());
        assertEquals("D:/metadata", model.getSource(0).location());
    }
}
