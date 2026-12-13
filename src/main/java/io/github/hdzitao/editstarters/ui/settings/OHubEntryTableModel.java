package io.github.hdzitao.editstarters.ui.settings;

import io.github.hdzitao.editstarters.ohub.OHubVersionEntry;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * 统一 OHub 版本匹配表。
 *
 * @version 5.0.0
 */
public class OHubEntryTableModel extends AbstractTableModel {
    private static final String[] COLUMNS = {"Name", "Version Range", "Metadata", "Type", "Enabled"};

    private final List<OHubVersionEntry> entries = new ArrayList<>();

    public void setEntries(List<OHubVersionEntry> values) {
        entries.clear();
        if (values != null) {
            entries.addAll(values);
        }
        fireTableDataChanged();
    }

    public List<OHubVersionEntry> getEntries() {
        return List.copyOf(entries);
    }

    public OHubVersionEntry getEntry(int row) {
        return entries.get(row);
    }

    public void addEntryAt(int index, OHubVersionEntry entry) {
        int target = Math.max(0, Math.min(index, entries.size()));
        entries.add(target, entry);
        fireTableRowsInserted(target, target);
    }

    public void removeEntry(int row) {
        if (row < 0 || row >= entries.size()) {
            return;
        }
        entries.remove(row);
        fireTableRowsDeleted(row, row);
    }

    public void move(int row, int offset) {
        int target = row + offset;
        if (row < 0 || row >= entries.size() || target < 0 || target >= entries.size()) {
            return;
        }
        OHubVersionEntry entry = entries.remove(row);
        entries.add(target, entry);
        fireTableRowsUpdated(Math.min(row, target), Math.max(row, target));
    }

    public void moveToTop(int row) {
        if (row <= 0 || row >= entries.size()) {
            return;
        }
        OHubVersionEntry entry = entries.remove(row);
        entries.add(0, entry);
        fireTableDataChanged();
    }

    /**
     * 替换官方条目，保留用户自定义条目
     */
    public void replaceOfficial(List<OHubVersionEntry> official) {
        List<OHubVersionEntry> user = entries.stream()
                .filter(entry -> !entry.official())
                .toList();
        entries.clear();
        entries.addAll(user);
        if (official != null) {
            entries.addAll(official);
        }
        fireTableDataChanged();
    }

    @Override
    public int getRowCount() {
        return entries.size();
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
        return columnIndex == 4 ? Boolean.class : String.class;
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        OHubVersionEntry entry = entries.get(rowIndex);
        return entry.official() ? columnIndex == 4 : true;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        OHubVersionEntry entry = entries.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> entry.name();
            case 1 -> entry.versionRange();
            case 2 -> entry.metadata();
            case 3 -> entry.official() ? "Official" : "Custom";
            case 4 -> entry.enabled();
            default -> null;
        };
    }

    @Override
    public void setValueAt(Object value, int rowIndex, int columnIndex) {
        OHubVersionEntry entry = entries.get(rowIndex);
        OHubVersionEntry updated = switch (columnIndex) {
            case 0 -> new OHubVersionEntry(entry.id(), String.valueOf(value), entry.versionRange(),
                    entry.metadata(), entry.official(), entry.enabled());
            case 1 -> new OHubVersionEntry(entry.id(), entry.name(), String.valueOf(value),
                    entry.metadata(), entry.official(), entry.enabled());
            case 2 -> new OHubVersionEntry(entry.id(), entry.name(), entry.versionRange(),
                    String.valueOf(value), entry.official(), entry.enabled());
            case 4 -> new OHubVersionEntry(entry.id(), entry.name(), entry.versionRange(),
                    entry.metadata(), entry.official(), Boolean.TRUE.equals(value));
            default -> entry;
        };
        entries.set(rowIndex, updated);
        fireTableCellUpdated(rowIndex, columnIndex);
    }
}
