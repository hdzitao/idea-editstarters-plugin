# 全面重构优化设计

- 日期：2026-12-12
- 版本：5.0.0
- 状态：待实施
- 范围：结构重构 + 小行为修复（用户已确认）

## 背景

插件在完成 IDEA 2026.3 构建升级、`DialogWrapper` 迁移和一轮逻辑修复后，内部仍有明显的结构问题：

- 手写责任链 `InitializrChain` 用可变下标单次推进，`InitializrRequest` 反向持有 chain；
- `CacheInitializr` 同时承担“取缓存”和“回写缓存”两种职责；
- `InitializrResponse` 是链成员各写各的可变大对象；
- metadata DTO 直接继承领域模型（`MetadataDependency extends Dependency` 等），并各自实现手工 `resolve()` 拷贝；
- 顶层接口 `EditStarters` 放在 `springboot` 包，`SpringBootBuilder` 只有一个实现；
- OHub URL 存在双斜杠、无超时、路径未校验等稳健性问题；
- 构建系统与 UI 存在少量实际缺陷（KTS 顶层块误命中、`Starter.equals` 空 id、间接依赖提示在写命令内弹窗等）；
- 仓库没有测试。

## 目标

1. 用组合替代手写责任链，明确“数据源 / 缓存 / 结果”的职责边界。
2. 分离远程 DTO、领域模型和映射逻辑。
3. 收敛 OHub 与 HTTP 的重复代码，修复稳健性问题。
4. 修复构建系统与 UI 的已知缺陷，不改变用户主流程。
5. 为纯逻辑增加单元测试，后续重构有回归保护。

## 非目标

- 不新增用户可见功能（不内置 metadata_map、不做 GitHub/Gitee 自动回退、不加多条目缓存）。
- 不改变插件 ID、动作入口、对话框布局和文案。
- 不重命名包，不迁移到 records（GUI Designer 与 Gson 持久化保持现状）。
- 不引入新的第三方依赖。

## 目标结构

```text
io.github.hdzitao.editstarters
├── buildsystem/          # BuildSystem、ProjectFile、DependencyScope
│   ├── maven/
│   └── gradle/
├── dependency/           # Coordinates、Dependency、Bom、Repository、Point(s)
├── springboot/           # SpringBoot、Module、Starter
├── initializr/           # Initializr、Request、Result、Pipeline、Service
├── startspringio/        # URL helper、MetadataMapper、metadata/ DTO
├── ohub/                 # OHub、GitHub、Gitee、metadata/ DTO
├── http/                 # JsonHttp
├── cache/                # InitializrCache、JSONConverter
├── ui/                   # 对话框与 action
│   └── swing/            # 表格模型
└── version/              # Version、VersionRange、Versions
```

删除：`springboot/EditStarters`、`springboot/SpringBootBuilder`、`startspringio/StartSpringIO`、`startspringio/StartSpringIO2SpringBoot`、`startspringio/metadata/Link`、`utils/CompatibilityUtils`、`cache/MemoryCache`。

## 关键设计

### 1. 数据源流水线

```java
public interface Initializr {
    @Nullable InitializrResult initialize(InitializrRequest request) throws InitializrException;
}
```

- `InitializrPipeline`：按顺序调用各数据源，返回第一个非 null 结果；全部未处理时返回 null。
- `CachedInitializr`：装饰器，包住整个 pipeline。
  - 启用缓存时先查 `InitializrCache`，命中返回 `InitializrResult(fromCache=true, cacheUpdateTime)`；
  - 未命中调用 delegate，非空且模块非空时回写缓存；
  - 缓存键仍为 `(url, version, 实际使用的 OHub 名称)`。
- `InitializrResult`：不可变结果，包含 `SpringBoot`、来源 `OHub`（可空）、`fromCache`、`cacheUpdateTime`。
- `InitializrService.load(request)`：组装 `CachedInitializr(InitializrPipeline(StartSpringInitializr, OHubInitializr))` 并返回结果。
- `InitializrRequest` 删除 `chain` 字段；`InitializrResponse` 删除。
- `InitializrException`：统一受检异常，消息包含源 URL 与原因。

行为变化：无。数据源顺序、缓存命中规则、空结果不缓存规则保持不变。

### 2. 模型分层

- 新增 `dependency/Coordinates`：`groupId`、`artifactId`、`version` 与空安全 `point()`（空值按 `""` 处理）。
- `Dependency extends Coordinates`（保留 `scope`）；`Bom extends Coordinates`；`Repository` 不变。
- metadata DTO 不再继承领域模型，只保留 Gson 字段与 getter/setter。
- 新增 `startspringio/MetadataMapper`：`new MetadataMapper(version).map(metadataConfig)` 返回 `SpringBoot`。
  - 负责 mapping 选择（`Versions.matchRange`）、BOM/repository 关联、空值与版本过滤；
  - 不依赖 IntelliJ `ContainerUtil`，保持可单测。
- `Starter` 的 `equals/hashCode`：`id` 非空用 `id`，否则回退到 `point()`。

行为变化：`Starter` 缺少 id 时不再互相相等；其余不变。

### 3. OHub 稳健性

- `OHub.basePath()` 不再带尾部 `/`；`getMetadataMapUrl()` 统一拼一次 `/`。
- `getMetadataUrl(fileName)` 校验文件名：只允许 `[A-Za-z0-9][A-Za-z0-9._-]*`，拒绝空值、绝对路径和 `..`。
- `Gitee` 增加 `NAME` 常量；`OHub.defaults()` 返回 GitHub + Gitee。
- `OHubMetaData.checkVersionRange` 直接委托 `Versions.matchRange`。
- `OHubBootVersion.match` 跳过 null 元素，遍历保持 `metadata_map.json` 顺序。
- 不增加自动回退、内置兜底或跨请求 metadata 缓存。

行为变化：非法 `metadataConfig` 会得到明确的异常信息，而不是请求畸形 URL。

### 4. HTTP

新增 `http/JsonHttp`：

```java
public static <T> T get(String url, Class<T> type) throws IOException
```

- 共享一个 `Gson`；
- `accept(HttpRequests.JSON_CONTENT_TYPE)`；
- 连接超时 5s、读取超时 15s；
- `StartSpringInitializr` 与 `OHubInitializr` 共用。

行为变化：网络异常从“可能长时间挂起”变为明确超时；异常消息带 URL。

### 5. 构建系统

- `ProjectFile.removeStarters` 返回被跳过的间接依赖 `List<Starter>`，不再直接弹 `Messages`；`BuildSystem.removeStarters` 透传返回值；`EditStartersDialog` 在写命令结束后统一提示。
- `ProjectFile.removeStarters` 删除同一坐标的所有重复标签，而不是只删第一个。
- `ProjectFile.addStarters` 跳过已存在的直接依赖；`addBoms` / `addRepositories` 把本批新建项计入“已存在”，避免同批重复。
- KTS 顶层块查找改为 `buildFile.getScript().getDeclarations()` 中筛选 `KtScriptInitializer`，避免命中 `buildscript { repositories { ... } }` 里的嵌套块。
- `PomXml` 根标签为空时给出明确异常；`MavenBuildSystem` / `GradleBuildSystem` 使用 `instanceof` 模式匹配与可读错误消息。
- 删除 `EditStarters` 接口，`BuildSystem` / `ProjectFile` 直接暴露方法。

行为变化：同批重复 BOM/repository 与重复依赖不再写入；间接依赖提示时机从写命令内移到写命令后（文案不变）。

### 6. UI

- `EditStartersDialog` 接收 `InitializrResult`。
- 新增 `ui/StarterSelection`：以 `point()` 为键维护初始集合与当前选中集合，`additions()` / `removals()` 在确认时计算，替代两个可漂移的 `HashSet`。
- 新增 `ui/StarterSearch`：`key(Starter)` 与 `filter(...)`，替代 `MemoryCache` 与对话框内联搜索逻辑。
- 新增 `ui/StarterFormatter`：`point(Starter)` 与 `description(Starter)`，空值安全。
- `InitializrDialog`：
  - URL `trim()` 后校验与保存；
  - 调用 `InitializrService.load`；
  - 捕获 `InitializrException`，记录日志并把异常消息拼入提示。
- 缓存/OHub 复选框保持表单里的 disabled 信息展示，tooltip 直接设置，不再挂 `mouseMoved` 监听。
- 删除 `MemoryCache`。

行为变化：搜索、勾选、确认的语义与现有实现一致；仅修复空 id 冲突与 tooltip 触发方式。

### 7. 测试

新增 `src/test/java`（JUnit 4）：

| 测试 | 覆盖 |
|---|---|
| `VersionsTest` | 解析、范围匹配、空/非法输入 |
| `CoordinatesTest` | 空安全 `point()`、`Points` 去重 |
| `StarterTest` | id / 坐标回退的 equals/hashCode |
| `StartSpringIoUrlTest` | 尾部斜杠、已带 `/metadata/config` |
| `MetadataMapperTest` | 模块、版本过滤、mapping、BOM/repository |
| `OHubUrlTest` | 双斜杠、非法文件名 |
| `OHubBootVersionTest` | 空列表、masterEnable、顺序匹配 |
| `InitializrCacheTest` | 缓存键（url/version/OHub）、空结果处理 |
| `SpringBootJsonTest` | 缓存 Gson roundtrip |
| `StarterSelectionTest` | 新增/删除 diff、空 id 场景 |
| `StarterSearchTest` | 大小写、坐标/名称匹配、空关键字 |

不测试需要真实 IDEA 进程的 PSI 与对话框。

## 风险与缓解

| 风险 | 缓解 |
|---|---|
| 删除 `InitializrResponse` 牵动 UI | 先改数据源与测试，再改 UI；每步 `compileJava` |
| DTO 去继承后 Gson 映射变化 | DTO 字段名与 JSON 保持一致；补 `MetadataMapperTest` |
| 缓存 XML 结构变化 | `InitializrCache.State` 字段保持不变，只改内存 API |
| KTS PSI 改动无法单测 | 只改用官方 `KtScript.getDeclarations()`；保留现有兜底异常 |
| `ProjectFile` 返回值改动波及 action | 编译期强制检查；UI 行为保持 |
| 测试需要 IDEA 类路径 | 纯逻辑测试避免 PSI/Application；用平台提供的 commons-lang3 |

## 验收标准

1. `./gradlew compileJava` 通过，无弃用警告。
2. `./gradlew test` 通过，新增测试全部绿灯。
3. `./gradlew buildPlugin verifyPluginStructure` 通过。
4. 手动 `runIde` 冒烟：URL 对话框、缓存命中、OHub 旧版本、Maven/Gradle/KTS 增删 starter 均正常。
5. 工作区按分区提交，历史可读。
