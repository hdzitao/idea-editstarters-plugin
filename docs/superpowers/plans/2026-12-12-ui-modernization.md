# UI 现代化实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 把 `InitializrDialog` 与 `EditStartersDialog` 从 `JFrame` 迁移到 `DialogWrapper`，使用标准 OK/Cancel 与 URL 错误提示，业务逻辑不变。

**Architecture:** 保留现有 GUI Designer 表单与布局，只移除表单中的自定义按钮；Java 侧改用 `DialogWrapper` 生命周期（`init()`、`createCenterPanel()`、`doOKAction()`、`show()` + exit code）。

**Tech Stack:** Java 21、IntelliJ Platform 2026.3.1、DialogWrapper、GUI Designer `.form`。

**关于测试：** 仓库没有自动化测试；验证方式是编译、`buildPlugin`、`verifyPluginStructure` 和 `runIde` 手动冒烟。

---

### Task 1: 修改两个表单，移除自定义按钮

**Files:**
- Modify: `src/main/java/io/github/hdzitao/editstarters/ui/InitializrDialog.form`
- Modify: `src/main/java/io/github/hdzitao/editstarters/ui/EditStartersDialog.form`

- [ ] **Step 1: InitializrDialog.form 删除 OK 按钮 grid**

把 `<grid id="94766" ... column-count="3" ...>` 改为 `column-count="2"`，并删除以下整块：

```xml
          <grid id="9538f" layout-manager="GridLayoutManager" row-count="1" column-count="1" same-size-horizontally="false" same-size-vertically="false" hgap="-1" vgap="-1">
            <margin top="0" left="0" bottom="0" right="0"/>
            <constraints>
              <grid row="0" column="2" row-span="1" col-span="1" vsize-policy="3" hsize-policy="3" anchor="0" fill="3" indent="0" use-parent-layout="false"/>
            </constraints>
            <properties/>
            <border type="none"/>
            <children>
              <component id="e7465" class="javax.swing.JButton" binding="buttonOK">
                <constraints>
                  <grid row="0" column="0" row-span="1" col-span="1" vsize-policy="0" hsize-policy="3" anchor="0" fill="1" indent="0" use-parent-layout="false"/>
                </constraints>
                <properties>
                  <text value="OK"/>
                </properties>
              </component>
            </children>
          </grid>
```

- [ ] **Step 2: EditStartersDialog.form 删除 OK/Cancel 按钮 grid**

把 `<grid id="47910" ... column-count="3" ...>` 改为 `column-count="2"`，并删除以下整块：

```xml
          <grid id="f3ff4" layout-manager="GridLayoutManager" row-count="1" column-count="2" same-size-horizontally="false" same-size-vertically="false" hgap="-1" vgap="-1">
            <margin top="0" left="0" bottom="0" right="0"/>
            <constraints>
              <grid row="0" column="2" row-span="1" col-span="1" vsize-policy="3" hsize-policy="3" anchor="0" fill="3" indent="0" use-parent-layout="false"/>
            </constraints>
            <properties/>
            <border type="none"/>
            <children>
              <component id="914b6" class="javax.swing.JButton" binding="buttonOK">
                <constraints>
                  <grid row="0" column="0" row-span="1" col-span="1" vsize-policy="0" hsize-policy="3" anchor="0" fill="1" indent="0" use-parent-layout="false"/>
                </constraints>
                <properties>
                  <text value="OK"/>
                </properties>
              </component>
              <component id="43bd5" class="javax.swing.JButton" binding="buttonCancel">
                <constraints>
                  <grid row="0" column="1" row-span="1" col-span="1" vsize-policy="0" hsize-policy="3" anchor="0" fill="1" indent="0" use-parent-layout="false"/>
                </constraints>
                <properties>
                  <text value="Cancel"/>
                </properties>
              </component>
            </children>
          </grid>
```

- [ ] **Step 3: 确认没有残留绑定**

Run: `grep -n "buttonOK\|buttonCancel" src/main/java/io/github/hdzitao/editstarters/ui/*.form`
Expected: 无输出。

---

### Task 2: 重写 InitializrDialog

**Files:**
- Modify: `src/main/java/io/github/hdzitao/editstarters/ui/InitializrDialog.java`

- [ ] **Step 1: 完整替换为以下内容**

```java
package io.github.hdzitao.editstarters.ui;

import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.ThrowableComputable;
import com.intellij.ui.CollectionComboBoxModel;
import com.intellij.ui.DocumentAdapter;
import com.intellij.util.containers.ContainerUtil;
import io.github.hdzitao.editstarters.cache.InitializrCache;
import io.github.hdzitao.editstarters.initializr.InitializrRequest;
import io.github.hdzitao.editstarters.initializr.InitializrResponse;
import io.github.hdzitao.editstarters.ohub.OHub;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Initializr UI
 *
 * @version 5.0.0
 */
public class InitializrDialog extends DialogWrapper implements FlowDialog {
    private JPanel contentPane;
    private JTextField urlInput;
    private JCheckBox enableCacheCheckBox;
    private JComboBox<OHub> oHubComboBox;

    private final InitializrRequest request;
    private final InitializrResponse response;

    private final static Pattern urlCheck = Pattern.compile("^https?://[-a-zA-Z0-9+&@#/%?=~_|!:,.;]*[-a-zA-Z0-9+&@#/%=~_|]");

    public InitializrDialog(InitializrRequest request, InitializrResponse response) {
        super(request.getProject(), true);
        this.request = request;
        this.response = response;

        setTitle("Spring Initializr Url");

        InitializrCache initializrCache = InitializrCache.getInstance(request.getProject());

        // url
        urlInput.setText(initializrCache.getUrl());
        urlInput.getDocument().addDocumentListener(new DocumentAdapter() {
            @Override
            protected void textChanged(@NotNull DocumentEvent e) {
                setErrorText(null);
            }
        });

        // cache 超15天默认不启动
        long updateTime = initializrCache.getUpdateTime();
        if (updateTime != 0 && System.currentTimeMillis() - updateTime > TimeUnit.DAYS.toMillis(15)) {
            enableCacheCheckBox.setSelected(false);
        }

        // OHub
        OHub[] supportedOHubs = request.getSupportedOHubs();
        if (ArrayUtils.isNotEmpty(supportedOHubs)) {
            oHubComboBox.setModel(new CollectionComboBoxModel<>(
                    Arrays.asList(supportedOHubs), ContainerUtil.find(supportedOHubs, oh ->
                    Objects.equals(initializrCache.getOHubName(), oh.getName()))));
        }

        init();
    }

    @Override
    protected JComponent createCenterPanel() {
        return contentPane;
    }

    @Override
    protected @Nullable JComponent getPreferredFocusedComponent() {
        return urlInput;
    }

    @Override
    protected void doOKAction() {
        String url = urlInput.getText();
        if (StringUtils.isNoneBlank(url) && urlCheck.matcher(url).find()) {
            request.setUrl(url);
            request.setEnableCache(enableCacheCheckBox.isSelected());
            request.setSelectedOHub((OHub) oHubComboBox.getSelectedItem());
            super.doOKAction();
        } else {
            setErrorText("Please enter a valid Spring Initializr URL.");
        }
    }

    @Override
    public void show() {
        super.show();
        if (getExitCode() == OK_EXIT_CODE) {
            next();
        }
    }

    @Override
    public void next() {
        // 执行初始化链
        try {
            ProgressManager progressManager = ProgressManager.getInstance();
            progressManager.runProcessWithProgressSynchronously((ThrowableComputable<Void, Exception>) () -> {
                progressManager.getProgressIndicator().setIndeterminate(true);
                request.getChain().initialize(request, response);
                return null;
            }, "Loading " + request.getUrl(), true, request.getProject());
        } catch (Exception ignore) {
            Messages.showErrorDialog("Initialization failed, please check the URL and network. If you confirm that there is no problem, please contact HdziTao.", "Initializr Chain Error");
            return;
        }

        new EditStartersDialog(request, response).show();
    }
}
```

- [ ] **Step 2: 编译验证**

Run: `./gradlew -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1" compileJava`
Expected: `BUILD SUCCESSFUL`。

---

### Task 3: 重写 EditStartersDialog

**Files:**
- Modify: `src/main/java/io/github/hdzitao/editstarters/ui/EditStartersDialog.java`

- [ ] **Step 1: 完整替换为以下内容**

```java
package io.github.hdzitao.editstarters.ui;

import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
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
import io.github.hdzitao.editstarters.initializr.InitializrResponse;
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

    public EditStartersDialog(InitializrRequest request, InitializrResponse response) {
        super(request.getProject(), true);
        this.project = request.getProject();
        setTitle("Edit Starters");

        // 是否使用缓存
        if (response.isEnableCache()) {
            cachedBox.setSelected(true);
            cachedBox.addMouseMotionListener(new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    cachedBox.setToolTipText(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                            .format(new Date(response.getCacheUpdateTime())));
                }
            });
        }

        // 是否启用Ohub
        if (response.isEnableOHub()) {
            oHubBox.setSelected(true);
            oHubBox.addMouseMotionListener(new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    oHubBox.setToolTipText(response.getOHub().getName());
                }
            });
        }

        // spring boot
        SpringBoot springBoot = response.getSpringBoot();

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
        moduleList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                searchField.setText("");
                String name = moduleList.getSelectedValue();
                starterTableModel.refresh(modules.getOrDefault(name, Collections.emptyList()));
            }
        });

        // 搜索框
        searchField.addDocumentListener(new DocumentAdapter() {
            @Override
            protected void textChanged(@NotNull DocumentEvent e) {
                String searchKey = searchField.getText().toLowerCase();
                if (StringUtils.isBlank(searchKey)) {
                    return;
                }
                moduleList.clearSelection();
                List<Starter> result = modules.values().stream()
                        .flatMap(Collection::stream)
                        .parallel()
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
    protected @Nullable JComponent getPreferredFocusedComponent() {
        return searchField;
    }

    @Override
    protected void doOKAction() {
        WriteCommandAction.runWriteCommandAction(project, () -> {
            buildSystem.addStarters(addStarters);
            buildSystem.removeStarters(removeStarters);
        });
        super.doOKAction();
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
```

- [ ] **Step 2: 编译验证**

Run: `./gradlew -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1" compileJava`
Expected: `BUILD SUCCESSFUL`。

---

### Task 4: 构建与结构校验

- [ ] **Step 1: 重新打包**

Run:

```bash
./gradlew -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1" buildPlugin verifyPluginStructure
```

Expected: `BUILD SUCCESSFUL`，无结构警告。

- [ ] **Step 2: 确认产物版本**

Run:

```bash
unzip -p build/distributions/idea-editstarters-plugin-5.0.0.zip 'idea-editstarters-plugin/lib/idea-editstarters-plugin-5.0.0.jar' > build/plugin-inspect.jar
unzip -p build/plugin-inspect.jar 'META-INF/plugin.xml' | grep -E "<version>|since-build"
rm -f build/plugin-inspect.jar
```

Expected: `<version>5.0.0</version>`、`<idea-version since-build="242" />`。

---

### Task 5: 沙箱冒烟测试（需图形环境）

- [ ] **Step 1: 启动沙箱**

Run:

```bash
./gradlew -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1" runIde
```

- [ ] **Step 2: 手动验证**

1. 打开 Spring Boot 项目，在 `pom.xml` 或 `build.gradle` 上右键 → Generate → Edit Starters。
2. 输入非法 URL，点 OK：应显示错误提示且对话框不关闭。
3. 输入合法 URL，点 OK：进度条执行后打开 Edit Starters 对话框。
4. 验证搜索、模块切换、勾选/取消 starter、OK 改写、Cancel 不修改、Enter/ESC。

---

### Task 6: 提交

- [ ] **Step 1: 提交 UI 改造**

```bash
git add src/main/java/io/github/hdzitao/editstarters/ui/InitializrDialog.java \
        src/main/java/io/github/hdzitao/editstarters/ui/InitializrDialog.form \
        src/main/java/io/github/hdzitao/editstarters/ui/EditStartersDialog.java \
        src/main/java/io/github/hdzitao/editstarters/ui/EditStartersDialog.form
git commit -m "refactor: migrate dialogs to DialogWrapper"
```
