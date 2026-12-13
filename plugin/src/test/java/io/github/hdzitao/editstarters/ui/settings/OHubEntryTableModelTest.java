package io.github.hdzitao.editstarters.ui.settings;

import io.github.hdzitao.editstarters.ohub.OHubVersionEntry;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.*;

public class OHubEntryTableModelTest {
    private static final OHubVersionEntry CUSTOM = new OHubVersionEntry("custom", "Custom",
            "[3.0.0,4.0.0)", "https://example.com/custom.json", false, true);
    private static final OHubVersionEntry OFFICIAL = new OHubVersionEntry("official", "Official",
            "[3.1.0,3.2.0)", "metadata_config_3_1_0.json", true, true);

    @Test
    public void replacesOfficialEntriesAndKeepsCustomOnes() {
        OHubEntryTableModel model = new OHubEntryTableModel();
        model.setEntries(Arrays.asList(CUSTOM));

        model.replaceOfficial(Arrays.asList(OFFICIAL));

        assertEquals(2, model.getRowCount());
        assertEquals("Custom", model.getEntry(0).name());
        assertEquals("Official", model.getEntry(1).name());
    }

    @Test
    public void onlyEnabledColumnIsEditable() {
        OHubEntryTableModel model = new OHubEntryTableModel();
        model.setEntries(Arrays.asList(OFFICIAL, CUSTOM));

        for (int row = 0; row < model.getRowCount(); row++) {
            assertFalse(model.isCellEditable(row, 0));
            assertFalse(model.isCellEditable(row, 1));
            assertFalse(model.isCellEditable(row, 2));
            assertFalse(model.isCellEditable(row, 3));
            assertTrue(model.isCellEditable(row, 4));
        }

        model.setValueAt(Boolean.FALSE, 0, 4);
        assertFalse(model.getEntry(0).enabled());
    }

    @Test
    public void supportsAddingRemovingAndMoving() {
        OHubEntryTableModel model = new OHubEntryTableModel();
        model.addEntryAt(0, CUSTOM);
        model.addEntryAt(1, OFFICIAL);

        model.move(1, -1);
        assertEquals("official", model.getEntry(0).id());

        model.moveToTop(1);
        assertEquals("custom", model.getEntry(0).id());

        model.removeEntry(0);
        assertEquals(1, model.getRowCount());
        assertEquals("official", model.getEntry(0).id());
    }
}
