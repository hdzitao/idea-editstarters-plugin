# EditStarters UI 现代化设计

- 日期：2026-12-12
- 版本：5.0.0
- 状态：已确认，待实现

## 目标

把两个基于普通 `JFrame` 的对话框迁移到 IntelliJ `DialogWrapper`，使用标准 OK/Cancel 按钮，改善在新版 IDEA（2024.2+ / 2026.3）下的外观与交互，同时保持现有业务逻辑不变。

## 已确认的决策

| 决策项 | 结论 |
|---|---|
| 对话框基类 | `DialogWrapper` |
| 按钮 | 移除表单里的自定义按钮，使用 `DialogWrapper` 标准 OK/Cancel |
| 无效 URL | 在对话框内显示错误提示（`setErrorText`），不再静默不响应 |
| 流程 | 保持两段式：Initializr URL 对话框 → 加载 → Edit Starters 对话框 |
| 业务逻辑 | starter 增删、搜索、模块、详情、缓存/OHub 选项全部不变 |

## 改造点

### InitializrDialog

- `extends DialogWrapper implements FlowDialog`。
- 删除 `JFrame frame`、`WindowAdapter`、ESC 监听、`dispose()`。
- 构造器末尾调用 `init()`（表单注入在 `super()` 之后、`init()` 之前完成）。
- `createCenterPanel()` 返回 `contentPane`；`getPreferredFocusedComponent()` 返回 `urlInput`。
- `doOKAction()` 校验 URL：合法则写入 `request` 并 `super.doOKAction()`；否则 `setErrorText(...)`。
- `show()`：`super.show()` 后判断 `getExitCode() == OK_EXIT_CODE`，再执行 `next()`。
- `next()` 逻辑不变（进度条执行初始化链 → 打开 EditStartersDialog）。

### EditStartersDialog

- `extends DialogWrapper implements FlowDialog`。
- 删除 `JFrame frame`、`WindowAdapter`、ESC 监听、`dispose()`、自定义按钮监听。
- `buildSystem` 提升为字段；`project` 保存为字段供 `doOKAction()` 使用。
- 构造器末尾调用 `init()`。
- `createCenterPanel()` 返回 `root`；`getPreferredFocusedComponent()` 返回 `searchField`。
- `doOKAction()`：在 `WriteCommandAction` 中执行增删，再 `super.doOKAction()`。
- 其余初始化（缓存/OHub 提示、版本框、列表模型、搜索、模块点击、详情监听）保持不变。

## 表单改动

- `InitializrDialog.form`：删除底部 OK 按钮所在的 `<grid id="9538f">`，外层按钮行 `column-count` 由 3 改为 2。
- `EditStartersDialog.form`：删除底部 OK/Cancel 按钮所在的 `<grid id="f3ff4">`，外层按钮行 `column-count` 由 3 改为 2；保留 `pointTextField`。
- 对应删除 Java 中的 `buttonOK` / `buttonCancel` 字段。

## 风险

- **表单注入时机**：`DialogWrapper` 的 `init()` 必须放在构造器末尾，确保表单字段已初始化。
- **`show()` 递归**：不能重写 `show()` 去调用 `showAndGet()`（后者内部会调用 `show()`）；使用 `super.show()` + `getExitCode()`。
- 标准按钮会改变底部布局高度，属预期外观变化。
- 两段式对话框中第二个对话框在第一个关闭后打开，模态行为正常。

## 实现结果（2026-12-12）

- 两个对话框已迁移到 `DialogWrapper`，表单自定义 OK/Cancel 已移除，改用标准按钮。
- `compileJava --rerun-tasks` 通过，无弃用警告。
- `buildPlugin` 与 `verifyPluginStructure` 通过。
- Plugin Verifier 对 IU-263.8311.190 结果为 **Compatible**。
- `runIde` 手动冒烟测试待执行（需图形环境）。

## 验证

1. `./gradlew compileJava --rerun-tasks` 无错误、无弃用警告。
2. `./gradlew buildPlugin verifyPluginStructure` 成功。
3. `./gradlew runIde` 手动验证：
   - `pom.xml` / `build.gradle` 右键 → Edit Starters 能打开 URL 对话框
   - 无效 URL 显示错误提示
   - 合法 URL 后进度条执行并打开 Edit Starters 对话框
   - 搜索、模块切换、勾选/取消 starter、OK 改写构建文件、Cancel 不修改
   - Enter 触发 OK，ESC 触发 Cancel
