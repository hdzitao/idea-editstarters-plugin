# 逻辑与 UI 优化记录

- 日期：2026-12-12
- 版本：5.0.0
- 状态：已实现

## 背景

在完成 IDEA 2026.3 构建升级与 DialogWrapper 迁移后，对全插件做一次逻辑审查，修复健壮性问题并优化交互。

## 修复项

### 1. 责任链尾部越界

`InitializrChain` 原来在最后一个 `OHubInitializr` 下传时执行 `chain[i++]` 会越界，依赖 `InitializrDialog` 捕获异常来提示失败。

- `InitializrChain.initialize`：`i >= chain.length` 时安全返回。
- `InitializrDialog.next`：链执行后检查 `response.getSpringBoot()` 是否为空、模块是否为空；为空时给出明确提示（版本 + 建议检查 URL/OHub），不再打开空的 Edit Starters 对话框。

### 2. 删除依赖的健壮性

`ProjectFile.removeStarters` 原有两个问题：

- `Collectors.toMap` 没有合并函数，pom 中存在重复 `groupId:artifactId` 时抛 `IllegalStateException`。
- 调用 `findOrCreateDependenciesTag`，在没有 `<dependencies>` 时为了删除而创建一个空标签。

修复：

- 新增 `findDependenciesTag()`（不存在返回 null，不创建），由 `PomXml`、`BuildGradle`、`BuildGradleKts` 实现；`removeStarters` 改用 find-only。
- `toMap` 增加 `(first, second) -> first` 合并函数。
- 没有 dependencies 标签时，所有目标按“间接依赖”提示，不修改文件。

### 3. 缓存键与 OHub

原缓存只按 `(url, version)` 命中，切换 OHub 会拿到上一次的结果；`putOHubName` 在 `state == null` 时还会 NPE。

修复：

- 缓存读取增加“当前选择的 OHub”参数：
  - 非 OHub 数据（`state.oHub == null`）对所有 OHub 选择有效。
  - OHub 数据只在选择同名 OHub 时命中。
- 写入缓存时保存“实际使用的 OHub”（`response.isEnableOHub()` 时才记录）。
- 新增 `isOHubCache()`，缓存命中时正确恢复响应里的 OHub 标记。
- 空结果（无模块）不写入缓存，避免后续一直命中无效数据。
- 移除 `putOHubName`，由 `putSpringBoot` 统一写入，消除空 state NPE。

### 4. 空值与异常防护

- `OHubBootVersion.match`：`metaDataList == null` 时返回 null。
- `OHubInitializr`：metadata map 为空、匹配结果为空、metadata 为空时安全回退到链尾；OHub 标记只在成功构建后设置。
- `StartSpringIO2SpringBoot`：对 configuration/dependencies/env/content/boms/repositories 全部做空值检查；仓库不存在时跳过。
- `MetadataDependency.resolve` / `MetaDataBom.resolve`：跳过没有 `compatibilityRange` 的 mapping。
- `Versions.parse` / `parseRange`：null 入参抛出明确异常。
- 新增 `Versions.matchRange`：所有版本范围匹配统一走它，空范围或格式错误返回 false，不再中断整个初始化；`MetadataConfig`、`OHubMetaData`、`MetadataDependency`、`MetaDataBom`、`StartSpringIO2SpringBoot` 均已切换。
- `MavenBuildSystem` / `GradleBuildSystem`：PSI 类型、Maven 项目模型、项目 basePath、Gradle 项目模型缺失时抛出可读异常。
- `EditStartersButtonAction`：构建系统读取失败、版本缺失或格式不支持时弹错误提示；`update` 在无 PSI 文件时明确禁用。

### 5. Gradle PSI 健壮性

- `BuildGradle`：闭包无参数、命名参数重复时不再抛底层异常。
- `BuildGradleKts`：lambda 体缺失时返回 null（find-only）或抛出带名称的明确异常；重复命名参数合并。

### 6. UI 优化

- `EditStartersDialog` 打开时默认选中第一个模块并展示其 starters，避免初始列表为空。
- 清空搜索框时恢复列表（有选中模块显示该模块，否则显示全部）。
- 搜索去掉不必要的 `.parallel()`。
- 搜索框增加 “Search starters” 占位提示。
- 模块点击时对 null 选择做保护。
- `TableValue` / `TableMouseClicker` 改用普通 `HashMap`（Swing EDT 单线程访问）。

## 行为变化（有意）

- 无匹配 metadata 时，先弹出明确错误，不再打开空的 Edit Starters 对话框。
- 在无 `<dependencies>` 的项目里删除依赖，不再创建空标签。
- 切换 OHub 后不会命中另一个 OHub 的缓存。
- Edit Starters 打开时默认展示第一个模块。

## 验证

- `compileJava --rerun-tasks`：通过，无弃用警告。
- `buildPlugin` + `verifyPluginStructure`：通过。
- Plugin Verifier（IU-263.8311.190）：**Compatible**。
- `runIde` 手动冒烟待执行（需图形环境）。
