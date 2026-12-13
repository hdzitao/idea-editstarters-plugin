# OHub 可配置与 metadata-tool 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 把插件拆成 `plugin` + `metadata-tool` 两个子项目；插件侧的旧版本数据源改为 IDEA 设置里可配置（GitHub 默认、可删除、支持 HTTP 和本地目录）；新增独立的 metadata 抓取/索引/校验工具与 GitHub Actions 定时任务。

**Architecture:** 插件运行时只消费配置的源；`OHubSource` 是纯数据，`OHubRepository` 按 HTTP/本地文件分派；多源按设置顺序 fallback。数据工具不依赖 IntelliJ SDK，负责抓取 start.spring.io、从历史 YAML 回填、生成带 sha256 的 `metadata_map.json` 并校验。

**Tech Stack:** Java 21（JDK 25 工具链）、Gradle 9.9.4、IntelliJ Platform Gradle Plugin 2.20.1、Gson、SnakeYAML、JUnit 4、GitHub Actions。

---

## Task 0: 提交缺失的链接模型文件

HEAD 中 `Starter`/`MetadataMapper` 已引用 `Link`/`MetadataLink`，但文件未提交，导致 HEAD 无法编译。

**Files:**
- Add: `src/main/java/io/github/hdzitao/editstarters/springboot/Link.java`
- Add: `src/main/java/io/github/hdzitao/editstarters/startspringio/metadata/MetadataLink.java`
- Add: `src/test/java/io/github/hdzitao/editstarters/ui/StarterFormatterTest.java`

- [ ] **Step 1: 提交**

```bash
git add src/main/java/io/github/hdzitao/editstarters/springboot/Link.java \
        src/main/java/io/github/hdzitao/editstarters/startspringio/metadata/MetadataLink.java \
        src/test/java/io/github/hdzitao/editstarters/ui/StarterFormatterTest.java
git commit -m "fix: add starter link model files"
```

- [ ] **Step 2: 验证 HEAD 可编译**

Run: `./gradlew -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1" test`
Expected: BUILD SUCCESSFUL

---

## Task 1: Gradle 多项目拆分

**Files:**
- Move: `src/` → `plugin/src/`
- Move: `build.gradle` → `plugin/build.gradle`
- Modify: `settings.gradle`, `.gitignore`, `plugin/build.gradle`, `README.md`, `CLAUDE.md`

- [ ] **Step 1: 移动文件**

```bash
git mv src plugin/src
git mv build.gradle plugin/build.gradle
```

- [ ] **Step 2: 新根 settings.gradle**

```groovy
rootProject.name = 'idea-editstarters-plugin'

include 'plugin'
include 'metadata-tool'
```

- [ ] **Step 3: 根 build.gradle**

```groovy
// 根项目只用于聚合子项目，具体配置见 plugin/ 和 metadata-tool/
```

- [ ] **Step 4: 修 plugin/build.gradle**

- changelog 路径改成根目录的 `CHANGELOG.md`：
  ```groovy
  changelog {
      path = rootProject.file('CHANGELOG.md').path
      headerParserRegex = ~/\d+\.\d+\.\d+/
  }
  ```
- 其余保持不变。

- [ ] **Step 5: .gitignore 覆盖子项目**

```
.gradle
.idea
**/build/
**/.intellijPlatform/
/**/.DS_Store
```

- [ ] **Step 6: 验证**

Run: `./gradlew -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1" :plugin:test`
Expected: BUILD SUCCESSFUL，27 tests

---

## Task 2: OHub 源模型与设置服务

**Files:**
- Create: `plugin/src/main/java/io/github/hdzitao/editstarters/ohub/OHubSource.java`
- Create: `plugin/src/main/java/io/github/hdzitao/editstarters/ohub/OHubSettings.java`
- Delete: `OHub.java`, `GitHub.java`, `Gitee.java`

**OHubSource**（record）：
- 字段：`id`、`name`、`location`、`enabled`
- `isRemote()`：location 以 `http://` / `https://` 开头
- `metadataMapLocation()`：远程 `location + "/metadata_map.json"`；本地 `Path.resolve`
- `metadataLocation(fileName)`：保留文件名白名单
- `selectionKey()`：`id + "@" + location`
- `static String validateLocation(String)`：合法返回 null，否则返回错误文案
- 本地路径规范化：`file:` URI 或绝对路径 → 绝对路径字符串

**OHubSettings**：
- `@Service(Service.Level.APP)` + `@State(name = "EditStartersSettings", storages = @Storage(value = "editstarters.xml", roamingType = DISABLED))`
- `State { List<SourceState> sources; boolean initialized; }`
- `getSources()`：未初始化时写入默认 GitHub；`initialized=true` 后完全以保存内容为准
- `getEnabledSources()`：过滤 disabled 和非法 location
- `setSources(List<OHubSource>)`、`restoreDefaults()`
- 默认 GitHub：
  `https://raw.githubusercontent.com/hdzitao/idea-editstarters-plugin/master/bootVersion`（id=`github`）

- [ ] 写 `OHubSourceTest`：URL 拼接、本地路径、非法路径、selectionKey。

---

## Task 3: 仓库抽象（HTTP + 本地文件）

**Files:**
- Create: `plugin/src/main/java/io/github/hdzitao/editstarters/ohub/OHubRepository.java`
- Create: `plugin/src/main/java/io/github/hdzitao/editstarters/ohub/DefaultOHubRepository.java`
- Modify: `plugin/src/main/java/io/github/hdzitao/editstarters/http/JsonHttp.java`

- `OHubRepository`：
  ```java
  OHubBootVersion loadMap(OHubSource source) throws IOException;
  MetadataConfig loadConfig(OHubSource source, String fileName) throws IOException;
  ```
- `DefaultOHubRepository`：远程走 `JsonHttp.get`，本地走 `Files.readString(path, UTF_8)` + `JsonHttp.fromJson`
- `JsonHttp` 增加 `public static <T> T fromJson(String json, Class<T> type)`

- [ ] 单测用临时目录放 `metadata_map.json` / `metadata_config_*.json`，验证本地加载。

---

## Task 4: 运行期改造（请求/结果/缓存/fallback）

**Files:**
- Modify: `InitializrRequest`：`List<OHubSource> supportedOHubs` + `String selectedOHubId`（null=Auto）
- Modify: `InitializrResult`：`@Nullable String oHubName`
- Modify: `InitializrCache`：state 增 `oHubKey`/`oHubId`/`oHubName`；`get/put` 使用 selectionKey
- Modify: `CachedInitializr`
- Modify: `OHubInitializr`：构造器注入 `OHubRepository`；按候选源顺序尝试；IOException 记录后继续；全部失败抛聚合异常；无匹配返回 null
- Modify: `InitializrService`：组装 `new OHubInitializr(new DefaultOHubRepository())`
- Modify: `InitializrDialog`：下拉框为 `Auto` + 启用源；无源时禁用下拉
- Modify: `EditStartersButtonAction`：从 `OHubSettings.getInstance().getEnabledSources()` 取源
- Modify: `EditStartersDialog`：tooltip 改用 `result.getOHubName()`

- [ ] 更新 `InitializrCacheTest`，新增 `OHubInitializrTest`（假仓库：第一个失败→第二个成功；全部失败→聚合异常；版本不匹配→null）。

---

## Task 5: 设置页

**Files:**
- Create: `plugin/src/main/java/io/github/hdzitao/editstarters/ui/settings/OHubSettingsConfigurable.java`
- Create: `plugin/src/main/java/io/github/hdzitao/editstarters/ui/settings/OHubTableModel.java`
- Modify: `plugin/src/main/resources/META-INF/plugin.xml`

- Settings > Tools > Edit Starters
- 表格：Name / Location / Enabled；工具栏：Add、Remove、Up、Down、Restore Defaults、Test
- Apply 用 `ConfigurationException` 做校验（名称非空、location 合法）
- Test 在后台线程加载 map，回显支持区间或错误
- plugin.xml 注册：
  ```xml
  <applicationConfigurable parentId="tools"
      instance="io.github.hdzitao.editstarters.ui.settings.OHubSettingsConfigurable"
      id="io.github.hdzitao.editstarters.settings" displayName="Edit Starters"/>
  ```

---

## Task 6: metadata-tool

**Files:**
- Create: `metadata-tool/build.gradle`
- Create: `metadata-tool/src/main/java/io/github/hdzitao/editstarters/metadata/Main.java`
- Create: `.../MetadataMap.java`, `.../Indexer.java`, `.../YamlConverter.java`, `.../HttpFetcher.java`
- Test: `.../YamlConverterTest.java`, `.../IndexerTest.java`

命令：

```bash
metadata-tool update   --base-url https://start.spring.io --data-dir bootVersion
metadata-tool backfill --version 3.5 --yaml <url-or-file> --data-dir bootVersion
metadata-tool verify   --data-dir bootVersion
```

- `update`：拉 `/metadata/config`，按 `bootVersions.content[].id` 的 minor line 写 `metadata_config_<x>_<y>_0.json`，range 为 `[x.y.0,x.(y+1).0)`，更新 map + sha256
- `backfill`：读 start.spring.io 的 `application.yml` 历史快照，把 `initializr.env` / `initializr.dependencies` 转成插件使用的 JSON（kebab → camel），写文件并更新 map
- `verify`：文件存在、JSON 可解析、`dependencies.content` 存在、sha256 匹配、区间合法且不重叠
- 无变化不重写文件

**build.gradle：**

```groovy
plugins { id 'java'; id 'application' }
java { toolchain { languageVersion = JavaLanguageVersion.of(21) } }
repositories {
    maven { url = uri('https://maven.aliyun.com/repository/public') }
    mavenCentral()
}
dependencies {
    implementation 'com.google.code.gson:gson:2.10.1'
    implementation 'org.yaml:snakeyaml:2.2'
    testImplementation 'junit:junit:4.13.2'
}
application { mainClass = 'io.github.hdzitao.editstarters.metadata.Main' }
tasks.named('run') { workingDir = rootProject.projectDir }
```

---

## Task 7: GitHub Actions

**Files:**
- Create: `.github/workflows/metadata.yml`

- `schedule` 每周一 + `workflow_dispatch`
- `permissions: contents: write`
- 步骤：checkout → setup-java 21 → `:metadata-tool:run update` → `verify` → 有 diff 才 commit `bootVersion/` 并 push
- 无变化时输出提示并正常结束

---

## Task 8: 文档与最终验证

- `CLAUDE.md`：更新目录结构、设置页、metadata-tool、CI 说明
- `README.md`：构建命令改为 `:plugin:buildPlugin`；说明新设置页
- 运行：`:plugin:test`、`:plugin:buildPlugin`、`:metadata-tool:test`
- 检查 `git status`，提交

---

## 风险与边界

- 不打包旧版本数据，无离线兜底。
- Gitee 不再是默认源，用户可自行添加任意 HTTP/本地路径。
- start.spring.io 历史 YAML 的字段拼写不稳定（`groupId` / `group-id`），转换器统一归一化。
- 默认 GitHub URL 仍指向 `master/bootVersion`，数据目录保持在仓库根。
