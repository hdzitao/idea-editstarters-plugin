package io.github.hdzitao.editstarters.ui.settings;

import io.github.hdzitao.editstarters.ohub.CustomVersion;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * 用户自定义版本表格。
 *
 * @version 5.0.0
 */
public class CustomVersionTableModel extends AbstractTableModel {
    private static final String[] COLUMNS = {"Name", "Version Range", "File / URL", "Enabled"};

    private final List<CustomVersion> versions = new ArrayList<>();

    public void setVersions(List<CustomVersion> values) {
        versions.clear();
        if (values != null) {
            versions.addAll(values);
        }
        fireTableDataChanged();
    }

    public List<CustomVersion> getVersions() {
        return List.copyOf(versions);
    }

    public CustomVersion getVersion(int row) {
        return versions.get(row);
    }

    public void addVersion(CustomVersion version) {
        versions.add(version);
        fireTableRowsInserted(versions.size() - 1, versions.size() - 1);
    }

    public void removeVersion(int row) {
        if (row < 0 || row >= versions.size()) {
            return;
        }
        versions.remove(row);
        fireTableRowsDeleted(row, row);
    }

    public void move(int row, int offset) {
        int target = row + offset;
        if (row < 0 || row >= versions.size() || target < 0 || target >= versions.size()) {
            return;
        }
        CustomVersion version = versions.remove(row);
        versions.add(target, version);
        fireTableRowsUpdated(Math.min(row, target), Math.max(row, target));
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
        return columnIndex == 3 ? Boolean.class : String.class;
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return true;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        CustomVersion version = versions.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> version.name();
            case 1 -> version.versionRange();
            case 2 -> version.location();
            case 3 -> version.enabled();
            default -> null;
        };
    }

    @Override
    public void setValueAt(Object value, int rowIndex, int columnIndex) {
        CustomVersion version = versions.get(rowIndex);
        CustomVersion updated = switch (columnIndex) {
            case 0 -> new CustomVersion(version.id(), String.valueOf(value), version.versionRange(),
                    version.location(), version.enabled());
            case 1 -> new CustomVersion(version.id(), version.name(), String.valueOf(value),
                    version.location(), version.enabled());
            case 2 -> new CustomVersion(version.id(), version.name(), version.versionRange(),
                    String.valueOf(value), version.enabled());
            case 3 -> new CustomVersion(version.id(), version.name(), version.versionRange(),
                    version.location(), Boolean.TRUE.equals(value));
            default -> version;
        };
        versions.set(rowIndex, updated);
        fireTableCellUpdated(rowIndex, columnIndex);
    }
}
