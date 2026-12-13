# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 这是什么

IntelliJ IDEA 插件（EditStarters），给 Spring Boot 项目提供图形化「Edit Starters」功能——勾选增删 starter 依赖，并直接改写
`pom.xml` / `build.gradle` / `build.gradle.kts`。Java 11 字节码（JDK 11 工具链编译），面向 IDEA 2020.1–2024.1
（`sinceBuild 201`，`untilBuild 241.*`）。

插件已恢复维护，与 IDEA 原生 edit starters 共存。

## 版本与分支

- 版本号规则：`起始兼容版本.大版本.小版本.补丁`，预发布加 `-beta`；第一位等于 `INTELLIJ_IDEA_SINCE_BUILD`。
- **git 分支名 = 版本号去掉 `-beta`**（分支代表线路起点，后续补丁仍在该分支上发布，用 tag 标记具体版本）。
- **`201.5.0.0` 分支**：支持 **201–241**，版本从 `201.5.0.0-beta` 起，只修 bug，`until-build=241.*`。
- **`242.5.0.0` 分支**：支持 **242+**，版本从 `242.5.0.0-beta` 起，新功能都在这里，`until-build` 留空。
- 同一线内功能/修复递增后三位（如 `201.5.0.1`、`201.5.1.0`）；第一位只在最低 IDE 版本变化时改。
- `master` 保留为 `242.5.0.0` 的集成分支；`5.0.0`、`3.x` 等为历史分支。

## 常用命令

```bash
./gradlew :plugin:build            # 编译插件
./gradlew :plugin:runIde           # 启动 IDEA 沙箱实例调试插件
./gradlew :plugin:buildPlugin      # 打插件 zip 包（plugin/build/distributions/）
./gradlew :plugin:patchPluginXml   # 写入 sinceBuild/untilBuild 和 changeNotes
```

- Gradle：根项目只做聚合和 `subprojects` 公共配置，不承载代码；唯一的子项目 `plugin/` 是 IDEA 插件，版本解析在插件的
  `version/` 包里。
- 构建统一用 **JDK 11**（编译目标 Java 11；2020.1 自带 JBR 11）。Gradle 也必须用 JDK 11 启动，根
  `build.gradle` 会直接拒绝 17/21；原因是 2020.1 的默认 vmoptions 含 JDK 14+ 已移除的 CMS 参数，且
  `buildSearchableOptions`/单测都需要平台的 JVM 参数。本机已装对应版本的 IDEA 时可用
  `-PideLocalPath=/path/to/idea` 避免下载平台，路径应与 `INTELLIJ_IDEA_VERSION` 一致。
- 单元测试：`./gradlew :plugin:test`；PSI/对话框仍需手动 `:plugin:runIde` 冒烟。
- 仓库用 `maven.aliyun.com` 镜像 + mavenCentral + JetBrains 平台仓库（国内网络考虑）。
- 版本号、IDE 版本等属性集中在根目录 `gradle.properties`（当前 `PROJECT_VERSION=201.5.0.0-beta`）。

## 架构（跨文件才能看懂的部分）

### 总体流程
点击「Edit Starters」→ `ui/EditStartersButtonAction.actionPerformed` → 构造 `BuildSystem` → 数据源流水线拉取可用 starters → 对话框勾选增删 → `WriteCommandAction` 内用 PSI 改写构建文件。

依赖单向分层：**数据源流水线 → 领域模型 → 构建系统(PSI) → UI**

| 层 | 包 |
|---|---|
| 入口/UI | `ui/`（`EditStartersButtonAction`、`EditStartersDialog`、`ui/settings/`） |
| 数据源流水线 | `initializr/` |
| 领域模型 | `springboot/`、`dependency/`、`version/` |
| metadata 映射 | `startspringio/`（`MetadataMapper`） |
| 构建系统(PSI) | `buildsystem/`（`ProjectFile` 抽象；Maven `PomXml`、Gradle `BuildGradle`/`BuildGradleKts`） |
| 外部源 | `startspringio/metadata`、`ohub/` |
| HTTP | `http/JsonHttp` |
| 缓存 | `cache/` |

### 数据源流水线（`initializr/`）
`InitializrService.load(request)` 组装 `CachedInitializr(InitializrPipeline(StartSpringInitializr, OHubInitializr))`：
- `Initializr.initialize(request)` 返回 `InitializrResult` 或 `null`（未处理），`InitializrPipeline` 按顺序取第一个非 null。
- **缓存永不过期**（国内网络慢的妥协）：`CachedInitializr` 命中直接返回带 `fromCache=true` 的结果，未命中才调用 pipeline 并回写 `InitializrCache`（projectService，JSON 持久化在项目里）。缓存键包含 URL、Boot 版本和实际使用的 OHub；缓存开关在设置页，超过 15 天的缓存会自动跳过。
- `StartSpringInitializr` 同步请求 start.spring.io 的 metadata（`http/JsonHttp` + Gson），版本不匹配返回 null。
- `OHubInitializr` 处理 start.spring.io 已下架的旧 Boot 版本。

### OHub / `bootVersion/` 旧版本机制

start.spring.io 升级后不再保留旧版本 metadata。数据由 `master` 分支根目录的 `bootVersion/` 提供（`metadata_map.json` +
`metadata_config_X_Y_0.json`），201 分支不包含这份数据。

- **统一配置**：`Settings > Tools > Edit Starters`（`ui/settings/OHubSettingsConfigurable`）集中管理 Spring Initializr URL、缓存开关、一个 OHub 地址和一张 OHub 版本表；点击 Edit Starters 不再弹出 URL 对话框。
- **OHub 地址**：默认 GitHub 的 `bootVersion` raw 地址；支持 HTTP(S) 或本地绝对目录。
- **统一版本表**：`Load Versions` 从 OHub 地址拉 `metadata_map.json` 生成 Official 行（保留用户自定义行）；`Add Custom...`
  弹窗填写名称、版本范围、文件或 URL，新增条目放在最前面。整张表只允许修改 Enabled 列，其余列只读；匹配按表格顺序，用户可上下移动或置顶。
- **运行期**：`StartSpringInitializr` → `OHubInitializr`；OHub 按表顺序匹配，Official 行把文件名拼到 OHub 地址下，Custom 行直接读文件/URL；如果表里没有 Official 行，运行时再拉一次 `metadata_map.json` 兜底。匹配失败的条目跳过，全部失败才抛聚合异常。
- **读取**：`OHubRepository.loadMap/loadConfig`，location 可以是完整 HTTP(S) URL 或本地文件路径。
- **缓存**：键包含 OHub 地址和统一版本表的签名，改表或改地址后自动失效。

**维护数据**：201 分支不再保存 `bootVersion/`，也没有 `metadata-tool`、`metadata-tool-runtime` 和 GitHub Actions；
插件默认 OHub 地址指向 `master` 分支的数据，需要本地数据时从那里取。

### 构建系统 / PSI（`buildsystem/`）
- `BuildSystem.from(dataContext)` 从 **IDEA 项目模型**读已存在依赖（Maven 用 `MavenProject.getDependencies()`，Gradle 用 ExternalSystem 的 `LibraryData`），不是解析文件文本。
- Spring Boot 项目判定：存在 `org.springframework.boot:spring-boot` 依赖；Boot 版本也由此依赖解析（`version/Versions.parse`）。
- `ProjectFile` 负责实际增删：`addStarters` 跳过已存在的直接依赖，并去重合并 BOM（dependencyManagement import）和 repository；`removeStarters` 删除对应 PsiElement（重复坐标全部删除），返回无法删除的间接依赖，由对话框统一提示。
- Gradle 按文件名选变体：`build.gradle` → Groovy `BuildGradle`，`build.gradle.kts` → Kotlin `BuildGradleKts`；KTS 顶层块只从 `KtScript.getDeclarations()` 中查找，避免命中 `buildscript { repositories { ... } }`。

### UI

- 对话框基于 `DialogWrapper` 并实现 `FlowDialog` 接口；使用标准 OK/Cancel，`EditStartersButtonAction` 直接按设置加载并调用
  `InitializrService`，`EditStartersDialog` 负责 starter 增删；Spring Initializr URL、缓存开关和 OHub 配置统一在设置页。
- 布局全部用代码构建（`GridBagLayout`/`BorderLayout`，尺寸用 `JBUI` 缩放），**不使用 GUI Designer `.form`**：JetBrains 已不再随
  IDE 提供表单设计器，仅有兼容用的注入编译器。
- 选中状态与增删 diff 由 `ui/StarterSelection` 维护（以 `groupId:artifactId` 为键）；搜索与展示文本分别在 `ui/StarterSearch`、`ui/StarterFormatter`。
- 详情面板用 HTML（`UIUtil.getHTMLEditorKit()`）展示，starter 的 guide/reference 链接来自 metadata `links`，点击通过
  `BrowserUtil` 打开；缓存里的旧数据没有 links。
- `EditStartersDialog` 顶部状态栏版本下拉框后面有 `Clear Cache`，二次确认后清理**当前项目**的 metadata 缓存。

## 备注 / 易踩坑

- 代码注释是中文；类上 `@version 3.2.0` 是包重命名残留，**不等于当前版本**（实际 201.5.0.0-beta）。
- 发版：改 `gradle.properties` 的 `PROJECT_VERSION`，`patchPluginXml` 会写入 sinceBuild/untilBuild，并从 `CHANGELOG.md` 生成
  changeNotes。
- 拉取 metadata 是**同步**网络调用，连接超时 5s、读取超时 15s；改动时注意不要在 EDT 上长时间阻塞。
- `metadata` DTO（`startspringio/metadata`、`ohub/metadata`）只描述远程 JSON，不继承领域模型；转换统一走 `MetadataMapper`。
- 仓库包含 `build/`（构建产物）和 `.idea/`，改动前注意区分。
