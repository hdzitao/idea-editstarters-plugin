package io.github.hdzitao.editstarters.ui;

import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.Messages;
import com.intellij.ui.CollectionComboBoxModel;
import com.intellij.ui.CollectionListModel;
import com.intellij.ui.DocumentAdapter;
import com.intellij.ui.SearchTextField;
import com.intellij.ui.components.JBList;
import com.intellij.ui.table.JBTable;
import com.intellij.util.ui.JBUI;
import io.github.hdzitao.editstarters.buildsystem.BuildSystem;
import io.github.hdzitao.editstarters.cache.MemoryCache;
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
import io.github.hdzitao.editstarters.ui.swing.WarpEditorKit;
import io.github.hdzitao.editstarters.version.Version;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * EditStarters UI
 *
 * @version 5.0.0
 */
public class EditStartersDialog extends DialogWrapper implements FlowDialog {
    private JPanel root;
    private JComboBox<Version> versionComboBox;
    private JBList<String> moduleList;
    private JBTable starterList;
    private SearchTextField searchField;
    private JCheckBox cachedBox;
    private JCheckBox oHubBox;
    private JTextPane descPane;
    private JTextField pointTextField;
    private JBTable selectedList;

    private final Project project;
    private final BuildSystem buildSystem;

    // 添加/删除的starters
    private final List<Dependency> existDependencies;
    private final Set<Starter> addStarters = new HashSet<>(64);
    private final Set<Starter> removeStarters = new HashSet<>(64);
    // point缓存
    private final MemoryCache<Starter, String> pointPaneCache = new MemoryCache<>(starter ->
            starter.getGroupId() + " > " + starter.getArtifactId());
    // 详情缓存
    private final MemoryCache<Starter, String> descPaneCache = new MemoryCache<>(starter ->
            starter.getName() + "\n\n" + starter.getDescription());
    // 搜索缓存
    private final MemoryCache<Starter, String> searchCache = new MemoryCache<>(starter ->
            (starter.getGroupId() + ":" + starter.getArtifactId() + "\t" + starter.getName()).toLowerCase());

    public EditStartersDialog(InitializrRequest request, InitializrResult result) {
        super(request.getProject(), true);
        this.project = request.getProject();
        setTitle("Edit Starters");

        // 是否使用缓存
        if (result.isFromCache()) {
            cachedBox.setSelected(true);
            cachedBox.addMouseMotionListener(new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    cachedBox.setToolTipText(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                            .format(new Date(result.getCacheUpdateTime())));
                }
            });
        }

        // 是否启用Ohub
        if (result.hasOHub()) {
            oHubBox.setSelected(true);
            oHubBox.addMouseMotionListener(new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    oHubBox.setToolTipText(result.getOHub().getName());
                }
            });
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
        descPane.setEditorKit(new WarpEditorKit());
        pointTextField.setBorder(JBUI.Borders.empty());
        StarterProcessor<Void> showDescListener = starter -> {
            // 详情
            descPane.setText(descPaneCache.get(starter));
            descPane.setCaretPosition(0);
            // point
            pointTextField.setText(pointPaneCache.get(starter));
            pointTextField.setCaretPosition(0);
            return null;
        };

        // 依赖信息
        Map<String, List<Starter>> modules = springBoot.getModules().stream()
                .collect(Collectors.toMap(Module::getName, Module::getValues, (o, n) -> o, LinkedHashMap::new));

        // selected/starter列表
        SelectedTableModel selectedTableModel = new SelectedTableModel(selectedList, modules.values().stream()
                .flatMap(List::stream)
                .filter(info -> Points.contains(existDependencies, info))
                .collect(Collectors.toList()));
        StarterTableModel starterTableModel = new StarterTableModel(starterList);
        // 添加/删除监听器
        // selected列表删除
        selectedTableModel.setRemoveProcessor(starter -> {
            removeStarter(starter);
            selectedTableModel.removeStarter(starter);
            // 刷新starter列表
            starterTableModel.fireTableDataChanged();
            return null;
        });
        // starter列表checkbox是否勾选
        starterTableModel.setCheckBoxValueProcessor(selectedTableModel::containsStarter);
        // starter列表添加
        starterTableModel.setAddProcessor(starter -> {
            addStarter(starter);
            selectedTableModel.addStarter(starter);
            return null;
        });
        // starter列表删除
        starterTableModel.setRemoveProcessor(starter -> {
            removeStarter(starter);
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
                starterTableModel.refresh(modules.getOrDefault(name, Collections.emptyList()));
            }
        });

        // 搜索框
        searchField.getTextEditor().getEmptyText().setText("Search starters");
        searchField.addDocumentListener(new DocumentAdapter() {
            @Override
            protected void textChanged(@NotNull DocumentEvent e) {
                String searchKey = searchField.getText().toLowerCase();
                if (StringUtils.isBlank(searchKey)) {
                    String name = moduleList.getSelectedValue();
                    starterTableModel.refresh(name == null
                            ? allStarters(modules)
                            : modules.getOrDefault(name, Collections.emptyList()));
                    return;
                }
                moduleList.clearSelection();
                List<Starter> result = modules.values().stream()
                        .flatMap(Collection::stream)
                        .filter(starter -> searchCache.get(starter).contains(searchKey))
                        .collect(Collectors.toList());
                starterTableModel.refresh(result);
            }
        });

        init();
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
            buildSystem.addStarters(addStarters);
            skipped.addAll(buildSystem.removeStarters(removeStarters));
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

    /**
     * 添加starter
     */
    private void addStarter(Starter starter) {
        if (Points.contains(existDependencies, starter)) {
            // 已经存在,不删除
            removeStarters.remove(starter);
        } else {
            // 不存在,需要添加
            addStarters.add(starter);
        }
    }

    /**
     * 删除starter
     */
    private void removeStarter(Starter starter) {
        if (Points.contains(existDependencies, starter)) {
            // 已存在, 需要删除
            removeStarters.add(starter);
        } else {
            // 不存在,不添加
            addStarters.remove(starter);
        }
    }
}
