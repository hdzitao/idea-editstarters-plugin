package io.github.hdzitao.editstarters.ui;

import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.Messages;
import com.intellij.ui.*;
import com.intellij.ui.components.JBList;
import com.intellij.ui.table.JBTable;
import com.intellij.util.ui.HTMLEditorKitBuilder;
import com.intellij.util.ui.JBUI;
import io.github.hdzitao.editstarters.buildsystem.BuildSystem;
import io.github.hdzitao.editstarters.cache.InitializrCache;
import io.github.hdzitao.editstarters.dependency.Dependency;
import io.github.hdzitao.editstarters.dependency.Points;
import io.github.hdzitao.editstarters.initializr.InitializrRequest;
import io.github.hdzitao.editstarters.initializr.InitializrResult;
import io.github.hdzitao.editstarters.springboot.Module;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.springboot.Starter;
import io.github.hdzitao.editstarters.ui.swing.SelectedTableModel;
import io.github.hdzitao.editstarters.ui.swing.StarterProcessor;
import io.github.hdzitao.editstarters.ui.swing.StarterTableModel;
import io.github.hdzitao.editstarters.version.Version;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.HyperlinkEvent;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

/**
 * EditStarters UI
 *
 * @version 5.0.0
 */
public class EditStartersDialog extends DialogWrapper {
    private final JPanel root;
    private final JComboBox<Version> versionComboBox = new JComboBox<>();
    private final JBList<String> moduleList = new JBList<>();
    private final JBTable starterList = new JBTable();
    private final SearchTextField searchField = new SearchTextField();
    private final JCheckBox cachedBox = new JCheckBox("Cached");
    private final JCheckBox oHubBox = new JCheckBox("OHub");
    private final JTextPane descPane = new JTextPane();
    private final JTextField pointTextField = new JTextField();
    private final JBTable selectedList = new JBTable();

    private final Project project;
    private final BuildSystem buildSystem;

    // 已经存在的依赖
    private final List<Dependency> existDependencies;
    // 选中状态与增删 diff
    private final StarterSelection selection;
    // 搜索前最后选中的 Module
    private String lastModule;

    public EditStartersDialog(InitializrRequest request, InitializrResult result) {
        super(request.getProject(), true);
        this.project = request.getProject();
        setTitle("Edit Starters");

        versionComboBox.setEnabled(false);
        cachedBox.setEnabled(false);
        oHubBox.setEnabled(false);
        pointTextField.setEditable(false);
        pointTextField.setOpaque(false);
        descPane.setEditable(false);
        descPane.setOpaque(false);
        descPane.setAutoscrolls(false);

        this.root = createRoot();

        // 是否使用缓存（信息展示）
        if (result.isFromCache()) {
            cachedBox.setSelected(true);
            cachedBox.setToolTipText(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                    .format(new Date(result.getCacheUpdateTime())));
        }

        // 是否启用Ohub（信息展示）
        if (result.hasOHub()) {
            oHubBox.setSelected(true);
            oHubBox.setToolTipText(result.getOHubName());
        }

        // spring boot
        SpringBoot springBoot = result.getSpringBoot();

        // boot版本选框
        versionComboBox.setModel(new CollectionComboBoxModel<>(
                Collections.singletonList(springBoot.getVersion()),
                springBoot.getVersion()
        ));
        versionComboBox.setEnabled(false);

        // build system
        buildSystem = request.getBuildSystem();

        // 已经存在的依赖
        existDependencies = buildSystem.getDependencies();

        // 显示详细信息
        configureDescPane();
        pointTextField.setBorder(JBUI.Borders.empty());
        StarterProcessor<Void> showDescListener = starter -> {
            // 详情
            descPane.setText(StarterFormatter.descriptionHtml(starter));
            descPane.setCaretPosition(0);
            // point
            pointTextField.setText(StarterFormatter.point(starter));
            pointTextField.setCaretPosition(0);
            return null;
        };

        // 依赖信息
        Map<String, List<Starter>> modules = springBoot.getModules().stream()
                .collect(Collectors.toMap(Module::getName, Module::getValues, (o, n) -> o, LinkedHashMap::new));

        // 初始选中项
        List<Starter> initialSelected = modules.values().stream()
                .flatMap(List::stream)
                .filter(starter -> Points.contains(existDependencies, starter))
                .collect(Collectors.toList());
        selection = new StarterSelection(initialSelected);

        // selected/starter列表
        SelectedTableModel selectedTableModel = new SelectedTableModel(selectedList, initialSelected);
        StarterTableModel starterTableModel = new StarterTableModel(starterList);
        // 添加/删除监听器
        // selected列表删除
        selectedTableModel.setRemoveProcessor(starter -> {
            selection.remove(starter);
            selectedTableModel.removeStarter(starter);
            // 刷新starter列表
            starterTableModel.fireTableDataChanged();
            return null;
        });
        // starter列表checkbox是否勾选
        starterTableModel.setCheckBoxValueProcessor(selection::isSelected);
        // starter列表添加
        starterTableModel.setAddProcessor(starter -> {
            selection.add(starter);
            selectedTableModel.addStarter(starter);
            return null;
        });
        // starter列表删除
        starterTableModel.setRemoveProcessor(starter -> {
            selection.remove(starter);
            selectedTableModel.removeStarter(starter);
            return null;
        });
        // 详情
        selectedTableModel.setShowDescListener(showDescListener);
        starterTableModel.setShowDescListener(showDescListener);
        // 准备解析
        selectedTableModel.ready();
        starterTableModel.ready();

        // Module列表
        moduleList.setModel(new CollectionListModel<>(modules.keySet()));
        if (!modules.isEmpty()) {
            moduleList.setSelectedIndex(0);
            lastModule = moduleList.getSelectedValue();
            starterTableModel.refresh(modules.values().iterator().next());
        }
        moduleList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                searchField.setText("");
                String name = moduleList.getSelectedValue();
                if (name == null) {
                    return;
                }
                lastModule = name;
                starterTableModel.refresh(modules.getOrDefault(name, Collections.emptyList()));
            }
        });

        // 搜索框
        searchField.getTextEditor().getEmptyText().setText("Search starters");
        searchField.addDocumentListener(new DocumentAdapter() {
            @Override
            protected void textChanged(@NotNull DocumentEvent e) {
                String searchKey = searchField.getText();
                if (StringUtils.isBlank(searchKey)) {
                    String name = moduleList.getSelectedValue();
                    if (name == null) {
                        name = lastModule;
                    }
                    if (name != null) {
                        moduleList.setSelectedValue(name, true);
                        starterTableModel.refresh(modules.getOrDefault(name, Collections.emptyList()));
                    } else {
                        starterTableModel.refresh(allStarters(modules));
                    }
                    return;
                }
                moduleList.clearSelection();
                starterTableModel.refresh(StarterSearch.filter(allStarters(modules), searchKey));
            }
        });

        init();
    }

    private static Dimension preferredDialogSize() {
        Rectangle bounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int width = Math.max(640, Math.min(820, bounds.width - 160));
        int height = Math.max(420, Math.min(540, bounds.height - 160));
        return JBUI.size(width, height);
    }

    private JPanel createRoot() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(JBUI.Borders.empty(10));

        GridBagConstraints top = new GridBagConstraints();
        top.gridx = 0;
        top.gridy = 0;
        top.weightx = 1;
        top.fill = GridBagConstraints.HORIZONTAL;
        panel.add(createTopBar(), top);

        GridBagConstraints center = new GridBagConstraints();
        center.gridx = 0;
        center.gridy = 1;
        center.weightx = 1;
        center.weighty = 1;
        center.fill = GridBagConstraints.BOTH;
        center.insets = JBUI.insets(8, 0, 8, 0);
        panel.add(createCenterPanelContent(), center);

        GridBagConstraints bottom = new GridBagConstraints();
        bottom.gridx = 0;
        bottom.gridy = 2;
        bottom.weightx = 1;
        bottom.fill = GridBagConstraints.HORIZONTAL;
        panel.add(createBottomBar(), bottom);

        panel.setPreferredSize(preferredDialogSize());
        return panel;
    }

    private JPanel createTopBar() {
        searchField.setPreferredSize(JBUI.size(300, searchField.getPreferredSize().height));

        JPanel status = new JPanel();
        status.setLayout(new BoxLayout(status, BoxLayout.X_AXIS));
        status.add(oHubBox);
        status.add(Box.createHorizontalStrut(JBUI.scale(8)));
        status.add(cachedBox);
        status.add(Box.createHorizontalStrut(JBUI.scale(8)));
        status.add(versionComboBox);

        JButton clearCache = new JButton("Clear Cache");
        clearCache.setToolTipText("Clear the cached Spring Initializr metadata for this project");
        clearCache.addActionListener(e -> clearCache());
        status.add(Box.createHorizontalStrut(JBUI.scale(8)));
        status.add(clearCache);

        JPanel bar = new JPanel(new BorderLayout(JBUI.scale(8), 0));
        bar.add(searchField, BorderLayout.WEST);
        bar.add(status, BorderLayout.EAST);
        return bar;
    }

    private JPanel createCenterPanelContent() {
        JPanel center = new JPanel(new GridBagLayout());
        addColumn(center, 0, createTableSection("Modules", moduleList), 1);
        addColumn(center, 1, createTableSection("Starters", starterList), 2.5);
        addColumn(center, 2, createRightColumn(), 2);
        return center;
    }

    private void addColumn(JPanel panel, int index, JComponent component, double weightx) {
        GridBagConstraints column = new GridBagConstraints();
        column.gridx = index;
        column.gridy = 0;
        column.weightx = weightx;
        column.weighty = 1;
        column.fill = GridBagConstraints.BOTH;
        column.insets = JBUI.insetsRight(8);
        panel.add(component, column);
    }

    private JPanel createRightColumn() {
        JScrollPane descScroll = new JScrollPane(descPane,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        descScroll.setBorder(JBUI.Borders.empty());
        descScroll.setOpaque(false);
        descScroll.getViewport().setOpaque(false);
        descScroll.setPreferredSize(JBUI.size(0, 75));

        JPanel column = new JPanel(new GridBagLayout());

        GridBagConstraints desc = new GridBagConstraints();
        desc.gridx = 0;
        desc.gridy = 0;
        desc.weightx = 1;
        desc.weighty = 1;
        desc.fill = GridBagConstraints.BOTH;
        desc.insets = JBUI.insetsBottom(8);
        column.add(descScroll, desc);

        GridBagConstraints selected = new GridBagConstraints();
        selected.gridx = 0;
        selected.gridy = 1;
        selected.weightx = 1;
        selected.weighty = 1;
        selected.fill = GridBagConstraints.BOTH;
        column.add(createTableSection("Selected", selectedList), selected);

        return column;
    }

    private JPanel createTableSection(String title, JComponent view) {
        JScrollPane scrollPane = new JScrollPane(view);
        scrollPane.setBorder(IdeBorderFactory.createBorder(SideBorder.ALL));

        JPanel section = new JPanel(new BorderLayout(0, JBUI.scale(4)));
        section.add(new JLabel(title), BorderLayout.NORTH);
        section.add(scrollPane, BorderLayout.CENTER);
        return section;
    }

    private JPanel createBottomBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.add(pointTextField, BorderLayout.CENTER);
        return bar;
    }

    private void clearCache() {
        int answer = Messages.showYesNoDialog(project,
                "Clear the Initializr cache for this project?\n"
                        + "Metadata will be loaded again next time.",
                "Clear Cache", "Clear", "Cancel", Messages.getQuestionIcon());
        if (answer != Messages.YES) {
            return;
        }

        InitializrCache.getInstance(project).clear();
        cachedBox.setSelected(false);
        cachedBox.setToolTipText(null);
        Messages.showInfoMessage(project, "Project cache cleared.", "Clear Cache");
    }

    /**
     * 详情面板使用 HTML，超链接可点击打开浏览器
     */
    private void configureDescPane() {
        descPane.setContentType("text/html");
        descPane.setEditorKit(HTMLEditorKitBuilder.simple());
        descPane.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        descPane.addHyperlinkListener(event -> {
            if (event.getEventType() != HyperlinkEvent.EventType.ACTIVATED) {
                return;
            }
            if (event.getURL() != null) {
                BrowserUtil.browse(event.getURL());
            } else if (StringUtils.isNotBlank(event.getDescription())) {
                BrowserUtil.browse(event.getDescription());
            }
        });
    }

    @Override
    protected JComponent createCenterPanel() {
        return root;
    }

    @Override
    public @Nullable JComponent getPreferredFocusedComponent() {
        return searchField;
    }

    @Override
    protected void doOKAction() {
        List<Starter> skipped = new ArrayList<>();
        WriteCommandAction.runWriteCommandAction(project, () -> {
            buildSystem.addStarters(selection.additions());
            skipped.addAll(buildSystem.removeStarters(selection.removals()));
        });
        if (!skipped.isEmpty()) {
            Messages.showInfoMessage(project,
                    "Indirect dependencies cannot be deleted:\n"
                            + skipped.stream().map(Starter::toString).collect(Collectors.joining("\n")),
                    "Remove Starters Info");
        }
        super.doOKAction();
    }

    private static List<Starter> allStarters(Map<String, List<Starter>> modules) {
        return modules.values().stream()
                .flatMap(Collection::stream)
                .collect(Collectors.toList());
    }
}
