package io.github.hdzitao.editstarters.ui.settings;

import io.github.hdzitao.editstarters.ohub.OHubSource;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * OHub 源配置表格
 *
 * @version 5.0.0
 */
public class OHubTableModel extends AbstractTableModel {
    private static final String[] COLUMNS = {"Name", "Location", "Enabled"};

    private final List<OHubSource> sources = new ArrayList<>();

    public void setSources(List<OHubSource> values) {
        sources.clear();
        if (values != null) {
            sources.addAll(values);
        }
        fireTableDataChanged();
    }

    public List<OHubSource> getSources() {
        return List.copyOf(sources);
    }

    public OHubSource getSource(int row) {
        return sources.get(row);
    }

    public void addSource(OHubSource source) {
        sources.add(source);
        fireTableRowsInserted(sources.size() - 1, sources.size() - 1);
    }

    public void removeSource(int row) {
        if (row < 0 || row >= sources.size()) {
            return;
        }
        sources.remove(row);
        fireTableRowsDeleted(row, row);
    }

    public void move(int row, int offset) {
        int target = row + offset;
        if (row < 0 || row >= sources.size() || target < 0 || target >= sources.size()) {
            return;
        }
        OHubSource source = sources.remove(row);
        sources.add(target, source);
        fireTableRowsUpdated(Math.min(row, target), Math.max(row, target));
    }

    @Override
    public int getRowCount() {
        return sources.size();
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
        return true;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        OHubSource source = sources.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> source.name();
            case 1 -> source.location();
            case 2 -> source.enabled();
            default -> null;
        };
    }

    @Override
    public void setValueAt(Object value, int rowIndex, int columnIndex) {
        OHubSource source = sources.get(rowIndex);
        OHubSource updated = switch (columnIndex) {
            case 0 -> new OHubSource(source.id(), String.valueOf(value), source.location(), source.enabled());
            case 1 -> new OHubSource(source.id(), source.name(), String.valueOf(value), source.enabled());
            case 2 -> new OHubSource(source.id(), source.name(), source.location(), Boolean.TRUE.equals(value));
            default -> source;
        };
        sources.set(rowIndex, updated);
        fireTableCellUpdated(rowIndex, columnIndex);
    }
}
