package io.github.hdzitao.editstarters.ui.swing;

import com.intellij.icons.AllIcons;
import com.intellij.ui.table.JBTable;
import io.github.hdzitao.editstarters.springboot.Starter;

import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * 已选择列表 model
 *
 * @version 3.2.0
 */
public class SelectedTableModel extends AbstractStarterTableModel {
    private static final int COLUMN_MAX = 2;
    private static final int REMOVE_BUTTON_INDEX = 0;
    private static final int STARTER_INDEX = 1;

    private static final int REMOVE_BUTTON_WIDTH = 20;

    private StarterProcessor<Void> removeProcessor;

    /**
     * 当前鼠标悬停的删除按钮所在行，-1 表示无
     */
    private int hoveredRow = -1;

    /**
     * 删除按钮渲染组件，所有行共用（渲染器只负责绘制）
     */
    private final JLabel removeButton = new JLabel();

    public SelectedTableModel(JBTable selectedTable, List<Starter> selected) {
        super(selected, selectedTable, COLUMN_MAX);

        removeButton.setOpaque(false);
        removeButton.setHorizontalAlignment(SwingConstants.CENTER);

        // 鼠标在删除按钮列移动时切换图标
        selectedTable.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                updateHover(e.getPoint());
            }
        });
        // 鼠标移出表格时恢复默认图标
        selectedTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                setHoveredRow(-1);
            }
        });
    }

    public void setRemoveProcessor(StarterProcessor<Void> removeProcessor) {
        this.removeProcessor = removeProcessor;
    }

    @Override
    protected void render() {
        // 渲染列
        TableColumnModel columnModel = table.getColumnModel();
        // 删除按钮列
        TableColumn removeBtnColumn = columnModel.getColumn(REMOVE_BUTTON_INDEX);
        // 大小
        setFixWidth(removeBtnColumn, REMOVE_BUTTON_WIDTH);
        // 渲染按钮(点击事件由 TableMouseClicker 处理，渲染器只负责显示)
        // 悬停行显示高亮图标，其余行显示普通图标
        removeBtnColumn.setCellRenderer((table, value, isSelected, hasFocus, row, column) -> {
            removeButton.setIcon(row == hoveredRow ? AllIcons.Actions.CloseHovered : AllIcons.Actions.Close);
            return removeButton;
        });
        // 点击事件
        mouseClicker.putListener(REMOVE_BUTTON_INDEX, rowIndex -> {
            if (inStarters(rowIndex) && removeProcessor != null) {
                removeProcessor.process(starters.get(rowIndex));
            }
        });
    }

    @Override
    protected void tableValue() {
        // starter
        starterTableValue(STARTER_INDEX);
    }

    @Override
    protected int getShowDescColumn() {
        return STARTER_INDEX;
    }

    /**
     * 根据鼠标位置更新悬停行
     */
    private void updateHover(Point point) {
        int row = table.rowAtPoint(point);
        int column = table.columnAtPoint(point);
        setHoveredRow(row >= 0 && column == REMOVE_BUTTON_INDEX ? row : -1);
    }

    /**
     * 设置悬停行，并只重绘变化的单元格
     */
    private void setHoveredRow(int row) {
        if (row == hoveredRow) {
            return;
        }

        int oldRow = hoveredRow;
        hoveredRow = row;
        repaintRemoveButton(oldRow);
        repaintRemoveButton(hoveredRow);
    }

    /**
     * 重绘某一行的删除按钮
     */
    private void repaintRemoveButton(int row) {
        if (row >= 0 && row < table.getRowCount()) {
            table.repaint(table.getCellRect(row, REMOVE_BUTTON_INDEX, true));
        }
    }

    /**
     * 数据变化后按当前鼠标位置重新计算悬停行
     */
    private void refreshHover() {
        Point point = table.getMousePosition();
        if (point == null) {
            setHoveredRow(-1);
        } else {
            updateHover(point);
        }
    }

    /**
     * 添加
     */
    public void addStarter(Starter starter) {
        starters.add(starter);
        fireTableDataChanged();
        refreshHover();
    }

    /**
     * 删除
     */
    public void removeStarter(Starter starter) {
        starters.remove(starter);
        fireTableDataChanged();
        refreshHover();
    }

    /**
     * 删除
     */
    public void removeStarter(int row) {
        starters.remove(row);
        fireTableDataChanged();
        refreshHover();
    }

    /**
     * 包含
     */
    public boolean containsStarter(Starter starter) {
        return starters.contains(starter);
    }
}
