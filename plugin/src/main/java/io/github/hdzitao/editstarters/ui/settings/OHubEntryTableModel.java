package io.github.hdzitao.editstarters.ui.settings;

import io.github.hdzitao.editstarters.ohub.OHubVersionEntry;

import javax.swing.table.AbstractTableModel;
import java.util.*;
import java.util.stream.Collectors;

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
        return Collections.unmodifiableList(new ArrayList<>(entries));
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
        Map<String, Boolean> enabledById = new LinkedHashMap<>();
        for (OHubVersionEntry entry : entries) {
            if (entry.official()) {
                enabledById.put(entry.id(), entry.enabled());
            }
        }

        List<OHubVersionEntry> user = entries.stream()
                .filter(entry -> !entry.official())
                .collect(Collectors.toList());
        entries.clear();
        entries.addAll(user);
        if (official != null) {
            for (OHubVersionEntry entry : official) {
                boolean enabled = enabledById.getOrDefault(entry.id(), entry.enabled());
                entries.add(new OHubVersionEntry(entry.id(), entry.name(), entry.versionRange(),
                        entry.metadata(), entry.official(), enabled));
            }
        }
        fireTableDataChanged();
    }

    public void removeOfficial() {
        entries.removeIf(OHubVersionEntry::official);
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
        return columnIndex == 4;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        OHubVersionEntry entry = entries.get(rowIndex);
        switch (columnIndex) {
            case 0:
                return entry.name();
            case 1:
                return entry.versionRange();
            case 2:
                return entry.metadata();
            case 3:
                return entry.official() ? "Official" : "Custom";
            case 4:
                return entry.enabled();
            default:
                return null;
        }
    }

    @Override
    public void setValueAt(Object value, int rowIndex, int columnIndex) {
        if (columnIndex != 4) {
            return;
        }

        OHubVersionEntry entry = entries.get(rowIndex);
        entries.set(rowIndex, new OHubVersionEntry(entry.id(), entry.name(), entry.versionRange(),
                entry.metadata(), entry.official(), Boolean.TRUE.equals(value)));
        fireTableCellUpdated(rowIndex, columnIndex);
    }
}
