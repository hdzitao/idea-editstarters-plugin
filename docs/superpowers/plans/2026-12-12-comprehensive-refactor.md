# 全面重构优化实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在不改变插件用户主流程的前提下，重构数据源、模型、OHub、构建系统与 UI 的内部结构，并补齐纯逻辑单元测试。

**Architecture:** 数据源改为 `CachedInitializr(InitializrPipeline(...))` 组合；metadata DTO 与领域模型分离，由 `MetadataMapper` 统一映射；OHub/HTTP 收敛到公共工具；构建系统与 UI 的既有缺陷一并修复。

**Tech Stack:** Java 21、IntelliJ Platform 2026.3、Gradle 9.9.4、JUnit 4、Gson。

**设计文档:** `docs/superpowers/specs/2026-12-12-comprehensive-refactor-design.md`

---

## Task 1: 领域模型基础与接口清理

**Files:**
- Create: `src/main/java/io/github/hdzitao/editstarters/dependency/Coordinates.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/dependency/Dependency.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/dependency/Bom.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/springboot/Starter.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/buildsystem/BuildSystem.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/buildsystem/ProjectFile.java`
- Delete: `src/main/java/io/github/hdzitao/editstarters/springboot/EditStarters.java`
- Delete: `src/main/java/io/github/hdzitao/editstarters/utils/CompatibilityUtils.java`

- [ ] **Step 1: 新增 `Coordinates`**

```java
package io.github.hdzitao.editstarters.dependency;

import org.apache.commons.lang3.StringUtils;

/**
 * groupId/artifactId/version 坐标
 *
 * @version 5.0.0
 */
public abstract class Coordinates implements Point {
    protected String groupId;
    protected String artifactId;
    protected String version;

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public String getArtifactId() {
        return artifactId;
    }

    public void setArtifactId(String artifactId) {
        this.artifactId = artifactId;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    @Override
    public String point() {
        return StringUtils.defaultString(groupId) + ":" + StringUtils.defaultString(artifactId);
    }
}
```

- [ ] **Step 2: `Dependency` 继承 `Coordinates`**

删除 `groupId/artifactId/version` 字段、getter/setter 和 `point()`，保留 `scope` 与三个构造器：

```java
public class Dependency extends Coordinates {
    protected String scope;

    public Dependency() {
    }

    public Dependency(String groupId, String artifactId, String version, String scope) {
        this.groupId = groupId;
        this.artifactId = artifactId;
        this.scope = scope;
        this.version = version;
    }

    public Dependency(String groupId, String artifactId, String version) {
        this(groupId, artifactId, version, null);
    }

    public Dependency(String groupId, String artifactId) {
        this(groupId, artifactId, null, null);
    }

    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }
}
```

- [ ] **Step 3: `Bom` 继承 `Coordinates`**

删除重复字段/getter/setter/`point()`，保留构造器：

```java
public class Bom extends Coordinates {
    public Bom() {
    }

    public Bom(String groupId, String artifactId, String version) {
        this.groupId = groupId;
        this.artifactId = artifactId;
        this.version = version;
    }

    public Bom(String groupId, String artifactId) {
        this(groupId, artifactId, null);
    }
}
```

- [ ] **Step 4: `Starter` 的 equals/hashCode 回退到坐标**

```java
private String identity() {
    return StringUtils.isNotBlank(id) ? id : point();
}

@Override
public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Starter starter)) return false;
    return Objects.equals(identity(), starter.identity());
}

@Override
public int hashCode() {
    return Objects.hash(identity());
}
```

增加 `org.apache.commons.lang3.StringUtils` 导入。

- [ ] **Step 5: 删除 `EditStarters` 接口**

- 删除 `springboot/EditStarters.java`。
- `BuildSystem`：去掉 `implements EditStarters`、对应 import 和两个方法的 `@Override`。
- `ProjectFile`：同上，保留 public 的 `addStarters` / `removeStarters`。

- [ ] **Step 6: 删除 `CompatibilityUtils`**

删除 `utils/CompatibilityUtils.java`，确认 `utils` 目录为空后一并删除。

- [ ] **Step 7: 编译**

```bash
./gradlew compileJava -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1"
```

Expected: BUILD SUCCESSFUL。

- [ ] **Step 8: 提交**

```bash
git add -A src/main/java
git commit -m "refactor: add coordinates base and fix starter identity"
```

---

## Task 2: metadata DTO 与领域模型分离

**Files:**
- Modify: `src/main/java/io/github/hdzitao/editstarters/startspringio/metadata/MetadataDependency.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/startspringio/metadata/MetaDataBom.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/startspringio/metadata/MetadataRepository.java`
- Delete: `src/main/java/io/github/hdzitao/editstarters/startspringio/metadata/Link.java`
- Create: `src/main/java/io/github/hdzitao/editstarters/startspringio/MetadataMapper.java`
- Create: `src/main/java/io/github/hdzitao/editstarters/startspringio/StartSpringIoUrl.java`
- Delete: `src/main/java/io/github/hdzitao/editstarters/startspringio/StartSpringIO.java`
- Delete: `src/main/java/io/github/hdzitao/editstarters/startspringio/StartSpringIO2SpringBoot.java`
- Delete: `src/main/java/io/github/hdzitao/editstarters/springboot/SpringBootBuilder.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/initializr/StartSpringInitializr.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/initializr/OHubInitializr.java`
- Test: `src/test/java/io/github/hdzitao/editstarters/startspringio/StartSpringIoUrlTest.java`
- Test: `src/test/java/io/github/hdzitao/editstarters/startspringio/MetadataMapperTest.java`

- [ ] **Step 1: DTO 去继承**

`MetadataDependency`：不再 `extends Dependency`，自己声明 `groupId/artifactId/version/scope` 及 getter/setter；删除 `links` 字段、`getLinks/setLinks`、`resolve`。保留 `id/name/description/compatibilityRange/bom/repository/mappings`。

`MetaDataBom`：不再 `extends Bom`，自己声明 `groupId/artifactId/version` 及 getter/setter；删除 `resolve`。保留 `repositories/mappings/compatibilityRange`。

`MetadataRepository`：不再 `extends Repository`，自己声明 `name/url` 及 getter/setter；删除 `resolve`。保留 `snapshotEnabled/releasesEnabled`。

删除 `Link.java`。

- [ ] **Step 2: 新增 `StartSpringIoUrl`**

```java
package io.github.hdzitao.editstarters.startspringio;

import org.apache.commons.lang3.StringUtils;

/**
 * start.spring.io metadata 地址
 *
 * @version 5.0.0
 */
public final class StartSpringIoUrl {
    private static final String CONFIG_PATH = "/metadata/config";

    private StartSpringIoUrl() {
    }

    public static String metadataConfig(String baseUrl) {
        String url = StringUtils.removeEnd(StringUtils.trimToEmpty(baseUrl), "/");
        return url.endsWith(CONFIG_PATH) ? url : url + CONFIG_PATH;
    }
}
```

- [ ] **Step 3: 新增 `MetadataMapper`**

```java
package io.github.hdzitao.editstarters.startspringio;

import io.github.hdzitao.editstarters.dependency.Bom;
import io.github.hdzitao.editstarters.dependency.Repository;
import io.github.hdzitao.editstarters.springboot.Module;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.springboot.Starter;
import io.github.hdzitao.editstarters.startspringio.metadata.*;
import io.github.hdzitao.editstarters.version.Version;
import io.github.hdzitao.editstarters.version.Versions;
import org.apache.commons.lang3.StringUtils;

import java.util.*;

/**
 * metadata DTO -> SpringBoot
 *
 * @version 5.0.0
 */
public final class MetadataMapper {
    private final Version version;

    public MetadataMapper(Version version) {
        this.version = version;
    }

    public SpringBoot map(MetadataConfig config) {
        List<Module> modules = new ArrayList<>();
        if (config == null) {
            return new SpringBoot(version, modules);
        }

        Configuration configuration = config.getConfiguration();
        Env env = configuration == null ? null : configuration.getEnv();
        Dependencies dependencies = config.getDependencies();
        if (dependencies == null || dependencies.getContent() == null) {
            return new SpringBoot(version, modules);
        }

        for (DependenciesContent content : dependencies.getContent()) {
            if (content == null) {
                continue;
            }

            Module module = new Module();
            module.setName(content.getName());
            module.setValues(new ArrayList<>());

            if (content.getContent() != null) {
                for (MetadataDependency dependency : content.getContent()) {
                    if (dependency == null) {
                        continue;
                    }
                    Starter starter = createStarter(resolveDependency(dependency), env);
                    if (isValid(starter)) {
                        module.getValues().add(starter);
                    }
                }
            }

            if (!module.getValues().isEmpty()) {
                modules.add(module);
            }
        }

        return new SpringBoot(version, modules);
    }

    private Starter createStarter(MetadataDependency content, Env env) {
        Starter starter = new Starter();
        starter.setId(content.getId());
        starter.setName(content.getName());
        starter.setDescription(content.getDescription());
        starter.setVersionRange(content.getCompatibilityRange());
        starter.setGroupId(content.getGroupId());
        starter.setArtifactId(content.getArtifactId());
        starter.setVersion(content.getVersion());
        starter.setScope(content.getScope());

        Map<String, MetaDataBom> boms = env == null ? null : env.getBoms();
        MetaDataBom bom = boms == null ? null : boms.get(content.getBom());
        if (bom != null) {
            MetaDataBom resolvedBom = resolveBom(bom);
            starter.setBom(new Bom(resolvedBom.getGroupId(), resolvedBom.getArtifactId(), resolvedBom.getVersion()));
            addRepositories(starter, resolvedBom.getRepositories(), env);
        }

        addRepository(starter, content.getRepository(), env);
        return starter;
    }

    private MetadataDependency resolveDependency(MetadataDependency source) {
        MetadataDependency resolved = copyDependency(source);
        MetadataDependency mapping = firstDependencyMapping(source.getMappings());
        if (mapping == null) {
            return resolved;
        }

        if (StringUtils.isNotBlank(mapping.getGroupId())) {
            resolved.setGroupId(mapping.getGroupId());
        }
        if (StringUtils.isNotBlank(mapping.getArtifactId())) {
            resolved.setArtifactId(mapping.getArtifactId());
        }
        if (StringUtils.isNotBlank(mapping.getVersion())) {
            resolved.setVersion(mapping.getVersion());
        }
        if (StringUtils.isNotBlank(mapping.getBom())) {
            resolved.setBom(mapping.getBom());
        }
        if (StringUtils.isNotBlank(mapping.getRepository())) {
            resolved.setRepository(mapping.getRepository());
        }
        return resolved;
    }

    private MetadataDependency copyDependency(MetadataDependency source) {
        MetadataDependency copy = new MetadataDependency();
        copy.setId(source.getId());
        copy.setName(source.getName());
        copy.setDescription(source.getDescription());
        copy.setCompatibilityRange(source.getCompatibilityRange());
        copy.setGroupId(source.getGroupId());
        copy.setArtifactId(source.getArtifactId());
        copy.setVersion(source.getVersion());
        copy.setScope(source.getScope());
        copy.setBom(source.getBom());
        copy.setRepository(source.getRepository());
        return copy;
    }

    private MetadataDependency firstDependencyMapping(List<MetadataDependency> mappings) {
        if (mappings == null) {
            return null;
        }
        for (MetadataDependency mapping : mappings) {
            if (mapping != null && Versions.matchRange(mapping.getCompatibilityRange(), version)) {
                return mapping;
            }
        }
        return null;
    }

    private MetaDataBom resolveBom(MetaDataBom source) {
        MetaDataBom resolved = new MetaDataBom();
        resolved.setGroupId(source.getGroupId());
        resolved.setArtifactId(source.getArtifactId());
        resolved.setVersion(source.getVersion());
        resolved.setRepositories(source.getRepositories());

        MetaDataBom mapping = firstBomMapping(source.getMappings());
        if (mapping == null) {
            return resolved;
        }

        if (StringUtils.isNotBlank(mapping.getGroupId())) {
            resolved.setGroupId(mapping.getGroupId());
        }
        if (StringUtils.isNotBlank(mapping.getArtifactId())) {
            resolved.setArtifactId(mapping.getArtifactId());
        }
        if (StringUtils.isNotBlank(mapping.getVersion())) {
            resolved.setVersion(mapping.getVersion());
        }
        if (mapping.getRepositories() != null && !mapping.getRepositories().isEmpty()) {
            resolved.setRepositories(mapping.getRepositories());
        }
        return resolved;
    }

    private MetaDataBom firstBomMapping(List<MetaDataBom> mappings) {
        if (mappings == null) {
            return null;
        }
        for (MetaDataBom mapping : mappings) {
            if (mapping != null && Versions.matchRange(mapping.getCompatibilityRange(), version)) {
                return mapping;
            }
        }
        return null;
    }

    private void addRepositories(Starter starter, List<String> repositoryIds, Env env) {
        if (repositoryIds == null) {
            return;
        }
        for (String repositoryId : repositoryIds) {
            addRepository(starter, repositoryId, env);
        }
    }

    private void addRepository(Starter starter, String repositoryId, Env env) {
        if (StringUtils.isBlank(repositoryId) || env == null || env.getRepositories() == null) {
            return;
        }

        MetadataRepository source = env.getRepositories().get(repositoryId);
        if (source == null) {
            return;
        }

        Repository repository = new Repository();
        repository.setName(source.getName());
        repository.setUrl(source.getUrl());
        repository.setSnapshot(source.isSnapshotEnabled());
        starter.addRepository(repositoryId, repository);
    }

    private boolean isValid(Starter starter) {
        if (StringUtils.isBlank(starter.getGroupId())) {
            return false;
        }
        return StringUtils.isBlank(starter.getVersionRange())
                || Versions.matchRange(starter.getVersionRange(), version);
    }
}
```

- [ ] **Step 4: 更新两个数据源**

`StartSpringInitializr`：

```java
String url = StartSpringIoUrl.metadataConfig(request.getUrl());
MetadataConfig metadata = HttpRequests.request(url).accept("application/json").connect(req ->
        gson.fromJson(req.readString(), MetadataConfig.class));
if (metadata == null || !metadata.match(version)) {
    chain.initialize(request, response);
    return;
}
response.setSpringBoot(new MetadataMapper(version).map(metadata));
```

`OHubInitializr`：把 `springIO2SpringBoot.buildSpringBoot(new StartSpringIO(version, metadata))` 替换为：

```java
response.setSpringBoot(new MetadataMapper(version).map(metadata));
```

删除 `StartSpringIO`、`StartSpringIO2SpringBoot`、`SpringBootBuilder`。

- [ ] **Step 5: 新增测试**

`StartSpringIoUrlTest`：

```java
package io.github.hdzitao.editstarters.startspringio;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class StartSpringIoUrlTest {
    @Test
    public void appendsConfigPath() {
        assertEquals("https://start.spring.io/metadata/config",
                StartSpringIoUrl.metadataConfig("https://start.spring.io"));
    }

    @Test
    public void trimsTrailingSlash() {
        assertEquals("https://start.spring.io/metadata/config",
                StartSpringIoUrl.metadataConfig("https://start.spring.io/"));
    }

    @Test
    public void keepsExistingConfigPath() {
        assertEquals("https://start.spring.io/metadata/config",
                StartSpringIoUrl.metadataConfig("https://start.spring.io/metadata/config"));
    }
}
```

`MetadataMapperTest`：用 Gson 解析小段 JSON，断言模块、版本过滤、mapping、BOM、repository：

```java
package io.github.hdzitao.editstarters.startspringio;

import com.google.gson.Gson;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.springboot.Starter;
import io.github.hdzitao.editstarters.startspringio.metadata.MetadataConfig;
import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import static org.junit.Assert.*;

public class MetadataMapperTest {
    private static final String JSON = """
            {
              "configuration": {
                "env": {
                  "boms": {
                    "spring-boot-dependencies": {
                      "groupId": "org.springframework.boot",
                      "artifactId": "spring-boot-dependencies",
                      "version": "3.1.0",
                      "repositories": ["spring-milestones"]
                    }
                  },
                  "repositories": {
                    "spring-milestones": {
                      "name": "Spring Milestones",
                      "url": "https://repo.spring.io/milestone",
                      "snapshotEnabled": false
                    }
                  }
                }
              },
              "dependencies": {
                "content": [
                  {
                    "name": "Web",
                    "content": [
                      {
                        "id": "web",
                        "name": "Spring Web",
                        "groupId": "org.springframework.boot",
                        "artifactId": "spring-boot-starter-web",
                        "bom": "spring-boot-dependencies"
                      },
                      {
                        "id": "old",
                        "name": "Old",
                        "groupId": "org.springframework.boot",
                        "artifactId": "old",
                        "compatibilityRange": "[1.0.0,2.0.0)"
                      },
                      {
                        "id": "mapped",
                        "name": "Mapped",
                        "mappings": [
                          {
                            "compatibilityRange": "3.0.0",
                            "groupId": "org.springframework.boot",
                            "artifactId": "mapped-artifact"
                          }
                        ]
                      }
                    ]
                  }
                ]
              }
            }
            """;

    @Test
    public void mapsModulesAndFiltersIncompatibleStarters() {
        MetadataConfig config = new Gson().fromJson(JSON, MetadataConfig.class);
        SpringBoot springBoot = new MetadataMapper(Versions.parse("3.1.0")).map(config);

        assertEquals(1, springBoot.getModules().size());
        assertEquals(2, springBoot.getModules().get(0).getValues().size());

        Starter web = springBoot.getModules().get(0).getValues().get(0);
        assertEquals("spring-boot-starter-web", web.getArtifactId());
        assertEquals("3.1.0", web.getBom().getVersion());
        assertEquals("https://repo.spring.io/milestone", web.getRepositories().get(0).getUrl());

        Starter mapped = springBoot.getModules().get(0).getValues().get(1);
        assertEquals("mapped-artifact", mapped.getArtifactId());
    }
}
```

注意：`mappings` 里 `compatibilityRange: "3.0.0"` 表示 `>=3.0.0`，与 `3.1.0` 匹配。

- [ ] **Step 6: 运行测试与编译**

```bash
./gradlew test --tests "*StartSpringIoUrlTest" --tests "*MetadataMapperTest" -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1"
./gradlew compileJava -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1"
```

Expected: BUILD SUCCESSFUL。

- [ ] **Step 7: 提交**

```bash
git add -A src
git commit -m "refactor: separate metadata dtos from domain model"
```

---

## Task 3: HTTP 工具与 OHub 稳健性

**Files:**
- Create: `src/main/java/io/github/hdzitao/editstarters/http/JsonHttp.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/ohub/OHub.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/ohub/GitHub.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/ohub/Gitee.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/ohub/metadata/OHubBootVersion.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/ohub/metadata/OHubMetaData.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/initializr/StartSpringInitializr.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/initializr/OHubInitializr.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/ui/EditStartersButtonAction.java`
- Test: `src/test/java/io/github/hdzitao/editstarters/ohub/OHubUrlTest.java`
- Test: `src/test/java/io/github/hdzitao/editstarters/ohub/metadata/OHubBootVersionTest.java`

- [ ] **Step 1: `JsonHttp`**

```java
package io.github.hdzitao.editstarters.http;

import com.google.gson.Gson;
import com.intellij.util.io.HttpRequests;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * JSON HTTP 请求
 *
 * @version 5.0.0
 */
public final class JsonHttp {
    private static final Gson GSON = new Gson();
    private static final int CONNECT_TIMEOUT_MS = 5_000;
    private static final int READ_TIMEOUT_MS = 15_000;

    private JsonHttp() {
    }

    public static <T> @Nullable T get(String url, Class<T> type) throws IOException {
        return HttpRequests.request(url)
                .accept(HttpRequests.JSON_CONTENT_TYPE)
                .connectTimeout(CONNECT_TIMEOUT_MS)
                .readTimeout(READ_TIMEOUT_MS)
                .connect(request -> GSON.fromJson(request.readString(), type));
    }
}
```

- [ ] **Step 2: OHub 收敛**

`OHub`：

```java
public abstract class OHub {
    private static final Pattern METADATA_FILE = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]*");

    protected abstract String basePath();

    public abstract String getName();

    public final String getMetadataMapUrl() {
        return basePath() + "/metadata_map.json";
    }

    public final String getMetadataUrl(String fileName) {
        String name = StringUtils.trimToEmpty(fileName);
        if (!METADATA_FILE.matcher(name).matches()) {
            throw new IllegalArgumentException("Invalid OHub metadata file: " + fileName);
        }
        return basePath() + "/" + name;
    }

    public static OHub[] defaults() {
        return new OHub[]{new GitHub(), new Gitee()};
    }

    @Override
    public final String toString() {
        return getName();
    }
}
```

`GitHub.basePath()` / `Gitee.basePath()` 去掉末尾 `/`；`Gitee` 增加 `public static final String NAME = "Gitee";`。

`OHubBootVersion.match` 循环内加 `metaDataElement != null`。

`OHubMetaData.checkVersionRange` 简化为：

```java
public boolean checkVersionRange(Version version) {
    return Versions.matchRange(versionRange, version);
}
```

- [ ] **Step 3: 数据源改用 `JsonHttp`**

`StartSpringInitializr`：

```java
String url = StartSpringIoUrl.metadataConfig(request.getUrl());
MetadataConfig metadata;
try {
    metadata = JsonHttp.get(url, MetadataConfig.class);
} catch (IOException e) {
    throw new IOException("Failed to load Spring Initializr metadata: " + url, e);
}
```

`OHubInitializr` 同样替换两处 `HttpRequests`，异常消息带 URL：

```java
OHubBootVersion oHubBootVersion;
try {
    oHubBootVersion = JsonHttp.get(metadataMapUrl, OHubBootVersion.class);
} catch (IOException e) {
    throw new IOException("Failed to load OHub metadata map: " + metadataMapUrl, e);
}
```

metadata config 同理。

- [ ] **Step 4: 动作使用 `OHub.defaults()`**

`EditStartersButtonAction`：`request.setSupportedOHubs(OHub.defaults());`，删除 `new GitHub()` / `new Gitee()`。

- [ ] **Step 5: 测试**

`OHubUrlTest`：

```java
package io.github.hdzitao.editstarters.ohub;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class OHubUrlTest {
    private static final class TestOHub extends OHub {
        @Override
        protected String basePath() {
            return "https://example.com/base";
        }

        @Override
        public String getName() {
            return "Test";
        }
    }

    private final OHub oHub = new TestOHub();

    @Test
    public void joinsMapUrlWithoutDoubleSlash() {
        assertEquals("https://example.com/base/metadata_map.json", oHub.getMetadataMapUrl());
    }

    @Test
    public void joinsMetadataUrl() {
        assertEquals("https://example.com/base/metadata_config_3_1_0.json",
                oHub.getMetadataUrl("metadata_config_3_1_0.json"));
    }

    @Test
    public void rejectsTraversalAndAbsolutePaths() {
        assertThrows(IllegalArgumentException.class, () -> oHub.getMetadataUrl("../secret.json"));
        assertThrows(IllegalArgumentException.class, () -> oHub.getMetadataUrl("/etc/passwd"));
        assertThrows(IllegalArgumentException.class, () -> oHub.getMetadataUrl(""));
    }
}
```

`OHubBootVersionTest`：构造列表，验证 `masterEnable=false`、null 列表、首个匹配。

- [ ] **Step 6: 运行测试与编译**

```bash
./gradlew test --tests "*OHubUrlTest" --tests "*OHubBootVersionTest" -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1"
./gradlew compileJava -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1"
```

- [ ] **Step 7: 提交**

```bash
git add -A src
git commit -m "refactor: harden ohub urls and share json http client"
```

---

## Task 4: 数据源流水线与结果对象

**Files:**
- Create: `src/main/java/io/github/hdzitao/editstarters/initializr/InitializrException.java`
- Create: `src/main/java/io/github/hdzitao/editstarters/initializr/InitializrResult.java`
- Create: `src/main/java/io/github/hdzitao/editstarters/initializr/InitializrPipeline.java`
- Create: `src/main/java/io/github/hdzitao/editstarters/initializr/CachedInitializr.java`
- Create: `src/main/java/io/github/hdzitao/editstarters/initializr/InitializrService.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/initializr/Initializr.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/initializr/InitializrRequest.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/initializr/StartSpringInitializr.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/initializr/OHubInitializr.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/cache/InitializrCache.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/ui/EditStartersButtonAction.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/ui/InitializrDialog.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/ui/EditStartersDialog.java`
- Delete: `src/main/java/io/github/hdzitao/editstarters/initializr/InitializrChain.java`
- Delete: `src/main/java/io/github/hdzitao/editstarters/initializr/InitializrResponse.java`
- Delete: `src/main/java/io/github/hdzitao/editstarters/initializr/CacheInitializr.java`
- Test: `src/test/java/io/github/hdzitao/editstarters/cache/InitializrCacheTest.java`
- Test: `src/test/java/io/github/hdzitao/editstarters/cache/SpringBootJsonTest.java`

- [ ] **Step 1: 新增结果与异常**

```java
public class InitializrException extends Exception {
    public InitializrException(String message, Throwable cause) { super(message, cause); }
    public InitializrException(String message) { super(message); }
}
```

```java
public final class InitializrResult {
    private final SpringBoot springBoot;
    private final OHub oHub;
    private final boolean fromCache;
    private final long cacheUpdateTime;

    public InitializrResult(SpringBoot springBoot, @Nullable OHub oHub, boolean fromCache, long cacheUpdateTime) {
        this.springBoot = springBoot;
        this.oHub = oHub;
        this.fromCache = fromCache;
        this.cacheUpdateTime = cacheUpdateTime;
    }

    public SpringBoot getSpringBoot() { return springBoot; }
    public @Nullable OHub getOHub() { return oHub; }
    public boolean hasOHub() { return oHub != null; }
    public boolean isFromCache() { return fromCache; }
    public long getCacheUpdateTime() { return cacheUpdateTime; }
}
```

- [ ] **Step 2: 接口与组合**

```java
public interface Initializr {
    @Nullable InitializrResult initialize(InitializrRequest request) throws InitializrException;
}
```

```java
public final class InitializrPipeline implements Initializr {
    private final List<Initializr> sources;

    public InitializrPipeline(Initializr... sources) {
        this.sources = List.of(sources);
    }

    @Override
    public @Nullable InitializrResult initialize(InitializrRequest request) throws InitializrException {
        for (Initializr source : sources) {
            InitializrResult result = source.initialize(request);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}
```

```java
public final class CachedInitializr implements Initializr {
    private final Initializr delegate;

    public CachedInitializr(Initializr delegate) {
        this.delegate = delegate;
    }

    @Override
    public @Nullable InitializrResult initialize(InitializrRequest request) throws InitializrException {
        InitializrCache cache = InitializrCache.getInstance(request.getProject());
        String url = request.getUrl();
        String version = request.getVersion().getOriginalText();
        OHub selectedOHub = request.getSelectedOHub();
        String selectedOHubName = selectedOHub == null ? null : selectedOHub.getName();

        if (request.isEnableCache()) {
            InitializrCache.CachedMetadata cached = cache.get(url, version, selectedOHubName);
            if (cached != null) {
                OHub sourceOHub = cached.oHubName() == null ? null : selectedOHub;
                return new InitializrResult(cached.springBoot(), sourceOHub, true, cached.updateTime());
            }
        }

        InitializrResult result = delegate.initialize(request);
        if (result != null && result.getSpringBoot() != null
                && !result.getSpringBoot().getModules().isEmpty()) {
            String oHubName = result.hasOHub() ? result.getOHub().getName() : null;
            cache.put(url, version, oHubName, result.getSpringBoot());
        }
        return result;
    }
}
```

```java
public final class InitializrService {
    private InitializrService() {
    }

    public static InitializrResult load(InitializrRequest request) throws InitializrException {
        Initializr pipeline = new InitializrPipeline(
                new StartSpringInitializr(),
                new OHubInitializr());
        return new CachedInitializr(pipeline).initialize(request);
    }
}
```

- [ ] **Step 3: 改造两个数据源**

`StartSpringInitializr.initialize`：

```java
Version version = request.getVersion();
String url = StartSpringIoUrl.metadataConfig(request.getUrl());
MetadataConfig metadata;
try {
    metadata = JsonHttp.get(url, MetadataConfig.class);
} catch (IOException e) {
    throw new InitializrException("Failed to load Spring Initializr metadata: " + url, e);
}
if (metadata == null || !metadata.match(version)) {
    return null;
}
return new InitializrResult(new MetadataMapper(version).map(metadata), null, false, 0L);
```

`OHubInitializr`：未选中 OHub、map 为空、无匹配、config 为空、metadata 为空时都 `return null`；成功时返回：

```java
return new InitializrResult(new MetadataMapper(version).map(metadata), oHub, false, 0L);
```

- [ ] **Step 4: 缓存 API 改为返回记录**

`InitializrCache` 增加：

```java
public record CachedMetadata(SpringBoot springBoot, @Nullable String oHubName, long updateTime) {
}
```

替换 `getSpringBoot`：

```java
public @Nullable CachedMetadata get(String url, String version, @Nullable String selectedOHubName) {
    if (!enable()
            || !Objects.equals(url, state.url)
            || !Objects.equals(version, state.version)
            || state.springBoot == null) {
        return null;
    }
    if (state.oHub == null) {
        return new CachedMetadata(state.springBoot, null, state.updateTime);
    }
    return Objects.equals(state.oHub, selectedOHubName)
            ? new CachedMetadata(state.springBoot, state.oHub, state.updateTime)
            : null;
}
```

`putSpringBoot` 改名为 `put`，参数 `project` 改名 `springBoot`；删除 `isOHubCache()`。保留 `enable()`、`getUrl()`、`getUpdateTime()`、`getOHubName()`。

- [ ] **Step 5: 请求对象删除 chain**

`InitializrRequest` 删除 `chain` 字段与 getter/setter。

- [ ] **Step 6: 动作与两个对话框**

`EditStartersButtonAction`：

```java
InitializrRequest request = new InitializrRequest();
request.setProject(project);
request.setBuildSystem(buildSystem);
request.setVersion(version);
request.setSupportedOHubs(OHub.defaults());

new InitializrDialog(request).show();
```

`InitializrDialog`：
- 构造器改为 `InitializrDialog(InitializrRequest request)`，字段 `private InitializrResult result;`
- `next()` 中：

```java
try {
    ProgressManager progressManager = ProgressManager.getInstance();
    result = progressManager.runProcessWithProgressSynchronously(
            (ThrowableComputable<InitializrResult, Exception>) () -> InitializrService.load(request),
            "Loading " + request.getUrl(), true, request.getProject());
} catch (Exception e) {
    LOG.warn("Failed to load initializr metadata", e);
    Messages.showErrorDialog("Initialization failed: " + e.getMessage()
            + "\nPlease check the URL and network.", "Initializr Error");
    return;
}

SpringBoot springBoot = result == null ? null : result.getSpringBoot();
if (springBoot == null || springBoot.getModules().isEmpty()) { ...原提示... }

new EditStartersDialog(request, result).show();
```

增加 `private static final Logger LOG = Logger.getInstance(InitializrDialog.class);`。

`EditStartersDialog` 构造器改为 `(InitializrRequest request, InitializrResult result)`：
- `response.isEnableCache()` → `result.isFromCache()`
- `response.getCacheUpdateTime()` → `result.getCacheUpdateTime()`
- `response.isEnableOHub()` → `result.hasOHub()`
- `response.getOHub()` → `result.getOHub()`
- `response.getSpringBoot()` → `result.getSpringBoot()`

删除 `InitializrChain`、`InitializrResponse`、`CacheInitializr`。

- [ ] **Step 7: 缓存测试**

`InitializrCacheTest`（直接 new，不依赖 Project）：

```java
package io.github.hdzitao.editstarters.cache;

import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.*;

public class InitializrCacheTest {
    private final InitializrCache cache = new InitializrCache();
    private final SpringBoot springBoot = new SpringBoot(Versions.parse("3.1.0"), Collections.emptyList());

    @Test
    public void genericEntryMatchesAnyOHub() {
        cache.put("https://start.spring.io/", "3.1.0", null, springBoot);
        assertNotNull(cache.get("https://start.spring.io/", "3.1.0", "GitHub"));
    }

    @Test
    public void oHubEntryOnlyMatchesSameOHub() {
        cache.put("https://start.spring.io/", "3.1.0", "GitHub", springBoot);
        assertNotNull(cache.get("https://start.spring.io/", "3.1.0", "GitHub"));
        assertNull(cache.get("https://start.spring.io/", "3.1.0", "Gitee"));
    }

    @Test
    public void mismatchedUrlOrVersionMisses() {
        cache.put("https://start.spring.io/", "3.1.0", null, springBoot);
        assertNull(cache.get("https://start.spring.io/", "3.2.0", null));
        assertNull(cache.get("https://other/", "3.1.0", null));
    }
}
```

`SpringBootJsonTest`：

```java
package io.github.hdzitao.editstarters.cache;

import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class SpringBootJsonTest {
    @Test
    public void roundTrip() {
        InitializrCache.SpringBootConverter converter = new InitializrCache.SpringBootConverter();
        SpringBoot source = new SpringBoot(Versions.parse("3.1.0"), Collections.emptyList());

        SpringBoot restored = converter.fromString(converter.toString(source));

        assertNotNull(restored);
        assertEquals("3.1.0", restored.getVersion().getOriginalText());
    }
}
```

- [ ] **Step 8: 编译与测试**

```bash
./gradlew test --tests "*InitializrCacheTest" --tests "*SpringBootJsonTest" -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1"
./gradlew compileJava -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1"
```

- [ ] **Step 9: 提交**

```bash
git add -A src
git commit -m "refactor: replace initializr chain with pipeline and result"
```

---

## Task 5: 构建系统健壮性

**Files:**
- Modify: `src/main/java/io/github/hdzitao/editstarters/buildsystem/ProjectFile.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/buildsystem/BuildSystem.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/buildsystem/maven/PomXml.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/buildsystem/maven/MavenBuildSystem.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/buildsystem/gradle/BuildGradleKts.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/buildsystem/gradle/GradleBuildSystem.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/ui/EditStartersDialog.java`

- [ ] **Step 1: `ProjectFile.removeStarters` 返回跳过项**

```java
public List<Starter> removeStarters(Collection<Starter> dependencies) {
    List<Starter> skipped = new ArrayList<>();
    if (dependencies == null || dependencies.isEmpty()) {
        return skipped;
    }

    Psi dependenciesTag = findDependenciesTag();
    if (dependenciesTag == null) {
        skipped.addAll(dependencies);
        return skipped;
    }

    Map<String, List<DependencyElement<?>>> elementsByPoint = new HashMap<>();
    for (Dependency dependency : findAllDependencies(dependenciesTag)) {
        if (dependency instanceof DependencyElement<?> element) {
            elementsByPoint.computeIfAbsent(dependency.point(), key -> new ArrayList<>()).add(element);
        }
    }

    for (Starter starter : dependencies) {
        List<DependencyElement<?>> elements = elementsByPoint.get(starter.point());
        if (elements == null || elements.isEmpty()) {
            skipped.add(starter);
            continue;
        }
        for (DependencyElement<?> element : elements) {
            PsiElement psiElement = element.getElement();
            if (psiElement != null) {
                psiElement.delete();
            }
        }
    }
    return skipped;
}
```

删除 `showIndirectDependencies` 与 `Messages` import。

- [ ] **Step 2: `ProjectFile.addStarters` 去重与批量 BOM/repo 去重**

```java
public void addStarters(Collection<Starter> dependencies) {
    if (dependencies == null || dependencies.isEmpty()) {
        return;
    }

    Psi existingTag = findDependenciesTag();
    Set<String> existingPoints = existingTag == null
            ? new HashSet<>()
            : findAllDependencies(existingTag).stream().map(Dependency::point).collect(Collectors.toSet());

    List<Starter> toCreate = new ArrayList<>();
    List<Bom> boms = new ArrayList<>();
    List<Repository> repositories = new ArrayList<>();
    for (Starter starter : dependencies) {
        if (existingPoints.add(starter.point())) {
            toCreate.add(starter);
        }
        Points.addUniq(boms, starter.getBom());
        Points.addAllUniq(repositories, starter.getRepositories());
    }

    if (!toCreate.isEmpty()) {
        Psi dependenciesTag = existingTag == null ? findOrCreateDependenciesTag() : existingTag;
        for (Starter starter : toCreate) {
            createDependencyTag(dependenciesTag, starter);
        }
    }

    addBoms(boms);
    addRepositories(repositories);
}
```

`addBoms` / `addRepositories`：创建后把该项加入 `allBoms` / `allRepos`，避免同批重复：

```java
for (Bom bom : boms) {
    if (!Points.contains(allBoms, bom)) {
        createBomTag(bomTag, bom);
        allBoms.add(bom);
    }
}
```

- [ ] **Step 3: `BuildSystem.removeStarters` 透传**

```java
public List<Starter> removeStarters(Collection<Starter> starters) {
    return projectFile.removeStarters(starters);
}
```

- [ ] **Step 4: KTS 顶层块**

```java
private KtScriptInitializer findTopLevelInitializer(String name) {
    KtScript script = buildFile.getScript();
    if (script == null) {
        return null;
    }

    Pattern regex = callNameRegex(name);
    for (KtDeclaration declaration : script.getDeclarations()) {
        if (declaration instanceof KtScriptInitializer initializer
                && regex.matcher(initializer.getText()).find()) {
            return initializer;
        }
    }
    return null;
}
```

`getOrCreateTopBlock` 与 `findTopBlock` 都改用该方法，删除原来的 `PsTreeUtil.findChildrenOfAnyType(buildFile, KtScriptInitializer.class)` 两处。

- [ ] **Step 5: Maven/Gradle 入口守卫与 `PomXml`**

`PomXml` 构造器：

```java
XmlDocument document = Objects.requireNonNull(file.getDocument(), "pom.xml document is null");
XmlTag root = document.getRootTag();
if (root == null) {
    throw new IllegalStateException("pom.xml has no root tag");
}
this.rootTag = root;
```

`MavenBuildSystem.from`：

```java
if (!(psiFile instanceof XmlFile xmlFile)) {
    throw new IllegalStateException("Not a pom.xml file");
}
PomXml pomXml = new PomXml(xmlFile);
```

`GradleBuildSystem.from`：

```java
AbstractBuildGradle<?> buildGradle;
if (GradleConstants.DEFAULT_SCRIPT_NAME.equals(name)) {
    if (!(psiFile instanceof GroovyFile groovyFile)) {
        throw new IllegalStateException("Not a Groovy build file.");
    }
    buildGradle = new BuildGradle(project, groovyFile);
} else if (GradleConstants.KOTLIN_DSL_SCRIPT_NAME.equals(name)) {
    if (!(psiFile instanceof KtFile ktFile)) {
        throw new IllegalStateException("Not a Kotlin build script.");
    }
    buildGradle = new BuildGradleKts(project, ktFile);
} else {
    throw new UnsupportedOperationException("Not support extension!");
}
```

- [ ] **Step 6: 对话框统一提示**

`EditStartersDialog.doOKAction`：

```java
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
```

(Task 6 会把 `addStarters/removeStarters` 换成 `selection`。)

- [ ] **Step 7: 编译**

```bash
./gradlew compileJava -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1"
```

- [ ] **Step 8: 提交**

```bash
git add -A src
git commit -m "fix: harden build file updates and gradle kts block lookup"
```

---

## Task 6: UI 逻辑抽取

**Files:**
- Create: `src/main/java/io/github/hdzitao/editstarters/ui/StarterSelection.java`
- Create: `src/main/java/io/github/hdzitao/editstarters/ui/StarterSearch.java`
- Create: `src/main/java/io/github/hdzitao/editstarters/ui/StarterFormatter.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/ui/EditStartersDialog.java`
- Modify: `src/main/java/io/github/hdzitao/editstarters/ui/InitializrDialog.java`
- Delete: `src/main/java/io/github/hdzitao/editstarters/cache/MemoryCache.java`
- Test: `src/test/java/io/github/hdzitao/editstarters/ui/StarterSelectionTest.java`
- Test: `src/test/java/io/github/hdzitao/editstarters/ui/StarterSearchTest.java`

- [ ] **Step 1: 新增 `StarterSelection`**

```java
package io.github.hdzitao.editstarters.ui;

import io.github.hdzitao.editstarters.springboot.Starter;

import java.util.*;

/**
 * 选中状态与增删 diff（以 groupId:artifactId 为键）
 *
 * @version 5.0.0
 */
public final class StarterSelection {
    private final Map<String, Starter> initial = new LinkedHashMap<>();
    private final Map<String, Starter> selected = new LinkedHashMap<>();

    public StarterSelection(Collection<Starter> initialSelected) {
        for (Starter starter : initialSelected) {
            if (starter != null) {
                initial.put(starter.point(), starter);
                selected.put(starter.point(), starter);
            }
        }
    }

    public boolean isSelected(Starter starter) {
        return starter != null && selected.containsKey(starter.point());
    }

    public void add(Starter starter) {
        if (starter != null) {
            selected.put(starter.point(), starter);
        }
    }

    public void remove(Starter starter) {
        if (starter != null) {
            selected.remove(starter.point());
        }
    }

    public Collection<Starter> additions() {
        List<Starter> result = new ArrayList<>();
        selected.forEach((point, starter) -> {
            if (!initial.containsKey(point)) {
                result.add(starter);
            }
        });
        return result;
    }

    public Collection<Starter> removals() {
        List<Starter> result = new ArrayList<>();
        initial.forEach((point, starter) -> {
            if (!selected.containsKey(point)) {
                result.add(starter);
            }
        });
        return result;
    }
}
```

- [ ] **Step 2: 新增 `StarterSearch` 与 `StarterFormatter`**

```java
public final class StarterSearch {
    private StarterSearch() {
    }

    public static String key(Starter starter) {
        return (StringUtils.defaultString(starter.getGroupId()) + ":"
                + StringUtils.defaultString(starter.getArtifactId()) + "\t"
                + StringUtils.defaultString(starter.getName())).toLowerCase(Locale.ROOT);
    }

    public static List<Starter> filter(Collection<Starter> starters, String keyword) {
        if (StringUtils.isBlank(keyword)) {
            return new ArrayList<>(starters);
        }
        String searchKey = keyword.toLowerCase(Locale.ROOT);
        return starters.stream()
                .filter(starter -> key(starter).contains(searchKey))
                .collect(Collectors.toList());
    }
}
```

```java
public final class StarterFormatter {
    private StarterFormatter() {
    }

    public static String point(Starter starter) {
        return StringUtils.defaultString(starter.getGroupId())
                + " > " + StringUtils.defaultString(starter.getArtifactId());
    }

    public static String description(Starter starter) {
        return StringUtils.defaultString(starter.getName())
                + "\n\n" + StringUtils.defaultString(starter.getDescription());
    }
}
```

- [ ] **Step 3: 对话框改用新组件**

`EditStartersDialog`：
- 删除 `MemoryCache` 字段与 import。
- 构造器：

```java
List<Starter> initialSelected = modules.values().stream()
        .flatMap(List::stream)
        .filter(starter -> Points.contains(existDependencies, starter))
        .collect(Collectors.toList());
selection = new StarterSelection(initialSelected);

SelectedTableModel selectedTableModel = new SelectedTableModel(selectedList, initialSelected);
```

- 监听器：

```java
selectedTableModel.setRemoveProcessor(starter -> {
    selection.remove(starter);
    selectedTableModel.removeStarter(starter);
    starterTableModel.fireTableDataChanged();
    return null;
});
starterTableModel.setCheckBoxValueProcessor(selection::isSelected);
starterTableModel.setAddProcessor(starter -> {
    selection.add(starter);
    selectedTableModel.addStarter(starter);
    return null;
});
starterTableModel.setRemoveProcessor(starter -> {
    selection.remove(starter);
    selectedTableModel.removeStarter(starter);
    return null;
});
```

- 详情：

```java
descPane.setText(StarterFormatter.description(starter));
...
pointTextField.setText(StarterFormatter.point(starter));
```

- 搜索：

```java
String searchKey = searchField.getText();
if (StringUtils.isBlank(searchKey)) {
    ...原模块/全部逻辑...
    return;
}
moduleList.clearSelection();
List<Starter> result = StarterSearch.filter(modules.values().stream()
        .flatMap(Collection::stream)
        .collect(Collectors.toList()), searchKey);
starterTableModel.refresh(result);
```

- `doOKAction` 使用 `selection`：

```java
buildSystem.addStarters(selection.additions());
skipped.addAll(buildSystem.removeStarters(selection.removals()));
```

- 删除旧的 `addStarter` / `removeStarter` 方法和 `addStarters` / `removeStarters` 字段。

- [ ] **Step 4: 缓存/OHub tooltip 与 URL trim**

`EditStartersDialog`：

```java
if (result.isFromCache()) {
    cachedBox.setSelected(true);
    cachedBox.setToolTipText(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
            .format(new Date(result.getCacheUpdateTime())));
}
if (result.hasOHub()) {
    oHubBox.setSelected(true);
    oHubBox.setToolTipText(result.getOHub().getName());
}
```

删除两个 `mouseMoved` 监听。

`InitializrDialog.doOKAction`：

```java
String url = StringUtils.trim(urlInput.getText());
if (StringUtils.isNotBlank(url) && urlCheck.matcher(url).matches()) {
    request.setUrl(url);
    ...
}
```

- [ ] **Step 5: 删除 `MemoryCache`**

- [ ] **Step 6: 测试**

`StarterSelectionTest`：

```java
package io.github.hdzitao.editstarters.ui;

import io.github.hdzitao.editstarters.springboot.Starter;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class StarterSelectionTest {
    private static Starter starter(String artifactId) {
        Starter starter = new Starter();
        starter.setGroupId("org.springframework.boot");
        starter.setArtifactId(artifactId);
        starter.setName(artifactId);
        return starter;
    }

    @Test
    public void computesAdditionsAndRemovals() {
        Starter web = starter("web");
        Starter jpa = starter("jpa");
        Starter security = starter("security");

        StarterSelection selection = new StarterSelection(List.of(web, jpa));
        selection.add(security);
        selection.remove(jpa);

        assertEquals(List.of(security), List.copyOf(selection.additions()));
        assertEquals(List.of(jpa), List.copyOf(selection.removals()));
    }

    @Test
    public void reAddingExistingStarterIsNotAnAddition() {
        Starter web = starter("web");
        StarterSelection selection = new StarterSelection(List.of(web));

        selection.remove(web);
        selection.add(web);

        assertTrue(selection.additions().isEmpty());
        assertTrue(selection.removals().isEmpty());
    }
}
```

`StarterSearchTest`：

```java
package io.github.hdzitao.editstarters.ui;

import io.github.hdzitao.editstarters.springboot.Starter;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

public class StarterSearchTest {
    private static Starter starter(String groupId, String artifactId, String name) {
        Starter starter = new Starter();
        starter.setGroupId(groupId);
        starter.setArtifactId(artifactId);
        starter.setName(name);
        return starter;
    }

    @Test
    public void matchesGroupArtifactAndName() {
        Starter web = starter("org.springframework.boot", "spring-boot-starter-web", "Spring Web");
        Starter jpa = starter("org.springframework.boot", "spring-boot-starter-data-jpa", "Spring Data JPA");

        assertEquals(List.of(web), StarterSearch.filter(List.of(web, jpa), "WEb"));
        assertEquals(List.of(jpa), StarterSearch.filter(List.of(web, jpa), "data-jpa"));
    }

    @Test
    public void blankKeywordReturnsAll() {
        Starter web = starter("g", "a", "A");
        assertEquals(1, StarterSearch.filter(List.of(web), " ").size());
    }
}
```

- [ ] **Step 7: 编译与测试**

```bash
./gradlew test --tests "*StarterSelectionTest" --tests "*StarterSearchTest" -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1"
./gradlew compileJava -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1"
```

- [ ] **Step 8: 提交**

```bash
git add -A src
git commit -m "refactor: extract starter selection, search and formatting"
```

---

## Task 7: 文档与整体验证

**Files:**
- Modify: `CLAUDE.md`

- [ ] **Step 1: 更新架构说明**

- 「数据源责任链」改为「数据源流水线」：`CachedInitializr(InitializrPipeline(StartSpringInitializr, OHubInitializr))`，结果对象 `InitializrResult`。
- 说明 metadata DTO 与领域模型分离、`MetadataMapper` 负责映射。
- 说明 `ProjectFile.removeStarters` 返回被跳过的间接依赖，由 UI 统一提示。
- 更新「易踩坑」：删除 `InitializrChain` 说明；补充网络超时（连接 5s/读取 15s）。
- 测试说明：仓库现在有 `src/test/java`，`./gradlew test` 可跑纯逻辑单测。

- [ ] **Step 2: 全量测试与构建**

```bash
./gradlew test -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1"
./gradlew buildPlugin verifyPluginStructure -PideLocalPath="C:/Program Files/JetBrains/IntelliJ IDEA 2026.3.1"
```

Expected: 全部 BUILD SUCCESSFUL。

- [ ] **Step 3: 检查产物**

```bash
ls -la build/distributions/
```

Expected: `idea-editstarters-plugin-5.0.0.zip` 更新时间正确。

- [ ] **Step 4: 提交**

```bash
git add CLAUDE.md
git commit -m "docs: describe pipeline architecture and tests"
```

---

## 手动验收（不可自动化）

- `./gradlew runIde` 启动沙箱。
- Maven 项目：URL 对话框 → 正常加载 → 勾选/取消 starter → OK，检查 `pom.xml`。
- Gradle Groovy 项目：同上，检查 `build.gradle`。
- Gradle Kotlin DSL 项目：检查 `build.gradle.kts`，特别确认 `buildscript { repositories { ... } }` 不被误写。
- 勾选 cached 时二次打开命中缓存；取消 cached 后重新拉取。
- 旧 Boot 版本（如 2.6）选择 OHub 加载成功。
- 删除间接依赖时，写命令结束后弹出提示。
- 无效 URL 显示行内错误，不关闭对话框。
