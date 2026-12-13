package io.github.hdzitao.editstarters.ui.settings;

import io.github.hdzitao.editstarters.ohub.OHubVersionEntry;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OHubEntryTableModelTest {
    private static final OHubVersionEntry CUSTOM = new OHubVersionEntry("custom", "Custom",
            "[3.0.0,4.0.0)", "https://example.com/custom.json", false, true);
    private static final OHubVersionEntry OFFICIAL = new OHubVersionEntry("official", "Official",
            "[3.1.0,3.2.0)", "metadata_config_3_1_0.json", true, true);

    @Test
    public void replacesOfficialEntriesAndKeepsCustomOnes() {
        OHubEntryTableModel model = new OHubEntryTableModel();
        model.setEntries(List.of(CUSTOM));

        model.replaceOfficial(List.of(OFFICIAL));

        assertEquals(2, model.getRowCount());
        assertEquals("Custom", model.getEntry(0).name());
        assertEquals("Official", model.getEntry(1).name());
    }

    @Test
    public void officialRowsOnlyAllowEnablingAndDisabling() {
        OHubEntryTableModel model = new OHubEntryTableModel();
        model.setEntries(List.of(OFFICIAL));

        assertFalse(model.isCellEditable(0, 0));
        assertFalse(model.isCellEditable(0, 1));
        assertFalse(model.isCellEditable(0, 2));
        assertTrue(model.isCellEditable(0, 4));

        model.setValueAt(Boolean.FALSE, 0, 4);
        assertFalse(model.getEntry(0).enabled());
    }

    @Test
    public void supportsAddingRemovingAndMoving() {
        OHubEntryTableModel model = new OHubEntryTableModel();
        model.addEntry(CUSTOM);
        model.addEntry(OFFICIAL);

        model.move(1, -1);
        assertEquals("official", model.getEntry(0).id());

        model.removeEntry(0);
        assertEquals(1, model.getRowCount());
        assertEquals("custom", model.getEntry(0).id());
    }
}
