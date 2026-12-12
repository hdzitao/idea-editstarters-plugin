package io.github.hdzitao.editstarters.startspringio;

import com.intellij.util.containers.ContainerUtil;
import io.github.hdzitao.editstarters.springboot.Module;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.springboot.SpringBootBuilder;
import io.github.hdzitao.editstarters.springboot.Starter;
import io.github.hdzitao.editstarters.startspringio.metadata.*;
import io.github.hdzitao.editstarters.version.Version;
import io.github.hdzitao.editstarters.version.Versions;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * 从StartSpringIO构建SpringBoot
 *
 * @version 3.2.0
 */
public class StartSpringIO2SpringBoot implements SpringBootBuilder<StartSpringIO> {
    @Override
    public SpringBoot buildSpringBoot(StartSpringIO startSpringIO) {
        Version version = startSpringIO.getVersion();
        List<Module> modules = getDeclaredModules(startSpringIO.getMetadataConfig(), version);

        // 删除无效项
        Iterator<Module> moduleIterator = modules.iterator();
        while (moduleIterator.hasNext()) {
            Module module = moduleIterator.next();
            List<Starter> infos = module.getValues();
            Iterator<Starter> infoIterator = infos.iterator();
            while (infoIterator.hasNext()) {
                Starter starter = infoIterator.next();
                if (StringUtils.isBlank(starter.getGroupId())) {
                    // 检查坐标
                    infoIterator.remove();
                } else if (StringUtils.isNoneBlank(starter.getVersionRange())
                        && !Versions.matchRange(starter.getVersionRange(), version)) {
                    // 版本范围检查
                    infoIterator.remove();
                }
            }
            // 删空了,就删除module
            if (infos.isEmpty()) {
                moduleIterator.remove();
            }
        }

        return new SpringBoot(version, modules);
    }

    private List<Module> getDeclaredModules(MetadataConfig metadataConfig, Version version) {
        List<Module> modules = new ArrayList<>();
        if (metadataConfig == null) {
            return modules;
        }

        Configuration configuration = metadataConfig.getConfiguration();
        Dependencies dependencies = metadataConfig.getDependencies();
        Env env = configuration == null ? null : configuration.getEnv();
        if (dependencies == null || ContainerUtil.isEmpty(dependencies.getContent())) {
            return modules;
        }

        for (DependenciesContent dependenciesContent : dependencies.getContent()) {
            if (dependenciesContent == null) {
                continue;
            }

            Module module = new Module();
            modules.add(module);

            module.setName(dependenciesContent.getName());
            module.setValues(new ArrayList<>());
            List<MetadataDependency> dependencyContent = dependenciesContent.getContent();
            if (ContainerUtil.isEmpty(dependencyContent)) {
                continue;
            }

            for (MetadataDependency content : dependencyContent) {
                if (content == null) {
                    continue;
                }

                content = content.resolve(version);
                Starter starter = new Starter();
                module.getValues().add(starter);

                starter.setId(content.getId());
                starter.setName(content.getName());
                starter.setDescription(content.getDescription());
                starter.setVersionRange(content.getCompatibilityRange());

                starter.setGroupId(content.getGroupId());
                starter.setArtifactId(content.getArtifactId());
                starter.setVersion(content.getVersion());
                starter.setScope(content.getScope());

                String bomId = content.getBom();
                Map<String, MetaDataBom> boms = env == null ? null : env.getBoms();
                MetaDataBom bom;
                if (StringUtils.isNoneBlank(bomId) && boms != null && (bom = boms.get(bomId)) != null) {
                    bom = bom.resolve(version);

                    starter.setBom(bom);

                    List<String> repositories = bom.getRepositories();
                    if (!ContainerUtil.isEmpty(repositories)) {
                        Map<String, MetadataRepository> repositoryMap = env.getRepositories();
                        if (repositoryMap != null) {
                            for (String rid : repositories) {
                                MetadataRepository repository = repositoryMap.get(rid);
                                if (repository != null) {
                                    starter.addRepository(rid, repository.resolve());
                                }
                            }
                        }
                    }
                }

                String repositoryId = content.getRepository();
                if (StringUtils.isNoneBlank(repositoryId)) {
                    Map<String, MetadataRepository> repositoryMap = env == null ? null : env.getRepositories();
                    MetadataRepository repository = repositoryMap == null ? null : repositoryMap.get(repositoryId);
                    if (repository != null) {
                        starter.addRepository(repositoryId, repository.resolve());
                    }
                }
            }
        }

        return modules;
    }
}
