package io.github.hdzitao.editstarters.startspringio;

import io.github.hdzitao.editstarters.dependency.Bom;
import io.github.hdzitao.editstarters.dependency.Repository;
import io.github.hdzitao.editstarters.springboot.Link;
import io.github.hdzitao.editstarters.springboot.Module;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.springboot.Starter;
import io.github.hdzitao.editstarters.startspringio.metadata.*;
import io.github.hdzitao.editstarters.version.Version;
import io.github.hdzitao.editstarters.version.Versions;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

        if (env != null && env.getBoms() != null) {
            addBom(starter, content.getBom(), env, new HashSet<>());
        }

        addRepository(starter, content.getRepository(), env);
        addLinks(starter, content.getLinks());
        return starter;
    }

    private MetadataDependency resolveDependency(MetadataDependency source) {
        MetadataDependency resolved = copyDependency(source);
        MetadataDependency mapping = firstDependencyMapping(source.getMappings());
        if (mapping != null) {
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
            if (mapping.getLinks() != null && !mapping.getLinks().isEmpty()) {
                resolved.setLinks(mapping.getLinks());
            }
        }

        if (StringUtils.isBlank(resolved.getGroupId())
                && StringUtils.isBlank(resolved.getArtifactId())
                && StringUtils.isNotBlank(resolved.getId())) {
            resolved.setGroupId("org.springframework.boot");
            resolved.setArtifactId("spring-boot-starter-" + resolved.getId());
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
        copy.setLinks(source.getLinks());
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
        resolved.setAdditionalBoms(source.getAdditionalBoms());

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
        if (mapping.getAdditionalBoms() != null && !mapping.getAdditionalBoms().isEmpty()) {
            resolved.setAdditionalBoms(mapping.getAdditionalBoms());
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

    private void addBom(Starter starter, String bomId, Env env, Set<String> visited) {
        if (StringUtils.isBlank(bomId) || !visited.add(bomId)) {
            return;
        }

        MetaDataBom source = env.getBoms().get(bomId);
        if (source == null) {
            return;
        }

        MetaDataBom resolvedBom = resolveBom(source);
        if (StringUtils.isNoneBlank(resolvedBom.getGroupId(), resolvedBom.getArtifactId())) {
            starter.addBom(new Bom(resolvedBom.getGroupId(), resolvedBom.getArtifactId(),
                    resolvedBom.getVersion()));
            addRepositories(starter, resolvedBom.getRepositories(), env);
        }

        if (resolvedBom.getAdditionalBoms() != null) {
            for (String additionalBom : resolvedBom.getAdditionalBoms()) {
                addBom(starter, additionalBom, env, visited);
            }
        }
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

    private void addLinks(Starter starter, List<MetadataLink> links) {
        if (links == null) {
            return;
        }

        String bootVersion = StringUtils.defaultIfBlank(version.getOriginalText(), version.toString());
        for (MetadataLink source : links) {
            if (source == null || StringUtils.isBlank(source.getHref())) {
                continue;
            }

            String href = source.getHref().replace("{bootVersion}", bootVersion);
            starter.addLink(new Link(source.getRel(), href, source.getTitle(), source.getDescription()));
        }
    }

    private boolean isValid(Starter starter) {
        if (StringUtils.isBlank(starter.getGroupId()) || StringUtils.isBlank(starter.getArtifactId())) {
            return false;
        }
        return StringUtils.isBlank(starter.getVersionRange())
                || Versions.matchRange(starter.getVersionRange(), version);
    }
}
