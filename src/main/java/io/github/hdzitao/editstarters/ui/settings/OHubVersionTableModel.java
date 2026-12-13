package io.github.hdzitao.editstarters.ui.settings;

import io.github.hdzitao.editstarters.ohub.OHubVersion;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * 设置页下方：已加载的版本映射。
 *
 * @version 5.0.0
 */
public class OHubVersionTableModel extends AbstractTableModel {
    private static final String[] COLUMNS = {"Version Range", "Metadata File", "Enabled"};

    private List<OHubVersion> versions = new ArrayList<>();

    public void setVersions(List<OHubVersion> versions) {
        this.versions = versions == null ? new ArrayList<>() : new ArrayList<>(versions);
        fireTableDataChanged();
    }

    @Override
    public int getRowCount() {
        return versions.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return columnIndex == 2 ? Boolean.class : String.class;
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        OHubVersion version = versions.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> version.versionRange();
            case 1 -> version.metadataConfig();
            case 2 -> version.enabled();
            default -> null;
        };
    }
}
