# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 这是什么

IntelliJ IDEA 插件（EditStarters），给 Spring Boot 项目提供图形化「Edit Starters」功能——勾选增删 starter 依赖，并直接改写 `pom.xml` / `build.gradle` / `build.gradle.kts`。Java 21 字节码（用 JDK 25 编译），基于 IDEA 2026.3.1（`sinceBuild 242`，`untilBuild` 无上限）。

插件已恢复维护，与 IDEA 原生 edit starters 共存。

## 常用命令

```bash
./gradlew build            # 编译
./gradlew runIde           # 启动 IDEA 沙箱实例调试插件
./gradlew buildPlugin      # 打插件 zip 包（build/distributions/）
./gradlew patchPluginXml   # 按 build.gradle 的 pluginConfiguration 写入 sinceBuild/untilBuild 和 changeNotes
```

- 构建需 JDK 25（2026.3 平台 class 版本为 25）；本机已装 IDEA 时可用 `./gradlew -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1" buildPlugin` 避免下载平台。
- 仓库里**没有任何测试**：build.gradle 配了 JUnit 依赖，但不存在 `src/test`，`test` 任务实际为空。
- 仓库用 `maven.aliyun.com` 镜像 + mavenCentral + JetBrains 平台仓库（国内网络考虑）。
- 版本号、IDE 版本等属性集中在 `gradle.properties`（当前 `PROJECT_VERSION=5.0.0`）。

## 架构（跨文件才能看懂的部分）

### 总体流程
点击「Edit Starters」→ `ui/EditStartersButtonAction.actionPerformed` → 构造 `BuildSystem` → 数据源责任链拉取可用 starters → 对话框勾选增删 → `WriteCommandAction` 内用 PSI 改写构建文件。

依赖单向分层：**数据源链 → 领域模型 → 构建系统(PSI) → UI**

| 层 | 包 |
|---|---|
| 入口/UI | `ui/`（`EditStartersButtonAction`、`EditStartersDialog`、`InitializrDialog`） |
| 数据源链 | `initializr/` |
| 领域模型 | `springboot/`、`dependency/`、`version/` |
| 构建系统(PSI) | `buildsystem/`（`ProjectFile` 抽象；Maven `PomXml`、Gradle `BuildGradle`/`BuildGradleKts`） |
| 外部源 | `startspringio/`、`ohub/` |
| 缓存 | `cache/` |

### 数据源责任链（`initializr/`）
`EditStartersButtonAction` 组链：`CacheInitializr` → `StartSpringInitializr` → `OHubInitializr`（`InitializrChain` 是手写责任链，每个成员自行决定处理或下传）。
- **缓存永不过期**（国内网络慢的妥协）：`CacheInitializr` 命中即返回，未命中才下传并回写 `InitializrCache`（projectService，JSON 持久化在项目里）。缓存键包含 URL、Boot 版本和实际使用的 OHub；想拿最新数据需在 UI 取消勾选 cached 选项。
- `StartSpringInitializr` 同步请求 start.spring.io 的 metadata（Gson 解析），版本不匹配则下传。
- `OHubInitializr` 处理 start.spring.io 已下架的旧 Boot 版本。

### OHub / `bootVersion/` 旧版本机制
start.spring.io 升级后不再保留旧版本 metadata，本项目把旧版本 metadata 固化在仓库根目录 `bootVersion/`，通过 **raw URL 远程下发**（不打包进插件）：
- `bootVersion/metadata_map.json`：Spring Boot 版本区间 → `metadata_config_X_Y_Z.json` 的映射。
- `ohub/GitHub.java`、`ohub/Gitee.java`：`basePath()` 指向 **master 分支** 的 raw 地址（GitHub raw + Gitee raw，Gitee 供国内）。

**新增旧版本支持**：往 `bootVersion/` 加 `metadata_config_*.json`，在 `metadata_map.json` 加版本区间条目，**并 push 到 master 分支**才生效。

### 构建系统 / PSI（`buildsystem/`）
- `BuildSystem.from(dataContext)` 从 **IDEA 项目模型**读已存在依赖（Maven 用 `MavenProject.getDependencies()`，Gradle 用 ExternalSystem 的 `LibraryData`），不是解析文件文本。
- Spring Boot 项目判定：存在 `org.springframework.boot:spring-boot` 依赖；Boot 版本也由此依赖解析（`version/Versions.parse`）。
- `ProjectFile` 负责实际增删：`addStarters` 创建 dependency 标签，并去重合并 BOM（dependencyManagement import）和 repository；`removeStarters` 删除对应 PsiElement，非直接依赖无法删除时弹提示。
- Gradle 按文件名选变体：`build.gradle` → Groovy `BuildGradle`，`build.gradle.kts` → Kotlin `BuildGradleKts`。

### UI
- 对话框基于 `DialogWrapper` 并实现 `FlowDialog` 接口；使用标准 OK/Cancel，`InitializrDialog` 负责 URL 校验与初始化链，`EditStartersDialog` 负责 starter 增删。
- 增删通过 diff 集合 `addStarters`/`removeStarters`，与「已存在依赖」（`existDependencies`）互斥判断。

## 备注 / 易踩坑

- 代码注释是中文；类上 `@version 3.2.0` 是包重命名残留，**不等于当前版本**（实际 5.0.0）。
- 发版：改 `gradle.properties` 的 `PROJECT_VERSION`，`patchPluginXml` 会按 `build.gradle` 的 `pluginConfiguration` 写入 sinceBuild/untilBuild，并从 `CHANGELOG.md` 生成 changeNotes。
- 拉取 metadata 是**同步** `HttpRequests` 网络调用，改动时注意不要在 EDT 上长时间阻塞。
- `InitializrChain` 用 `chain[i++]` 推进，非线程安全，设计上每次请求只调用一次；链尾安全返回，无结果时由 `InitializrDialog` 提示。
- 仓库包含 `build/`（构建产物）和 `.idea/`，改动前注意区分。
