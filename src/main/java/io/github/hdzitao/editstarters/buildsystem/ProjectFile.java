package io.github.hdzitao.editstarters.buildsystem;

import com.intellij.psi.PsiElement;
import io.github.hdzitao.editstarters.dependency.Bom;
import io.github.hdzitao.editstarters.dependency.Dependency;
import io.github.hdzitao.editstarters.dependency.Points;
import io.github.hdzitao.editstarters.dependency.Repository;
import io.github.hdzitao.editstarters.springboot.Starter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * pom.xml和build.gradle项目文件
 *
 * @version 5.0.0
 */
public abstract class ProjectFile<Psi extends PsiElement> {
    protected final static String EMPTY = "";

    /**
     * 查找或创建 dependencies
     */
    protected abstract Psi findOrCreateDependenciesTag();

    /**
     * 查找 dependencies（不存在时返回 null，不创建）
     */
    protected abstract Psi findDependenciesTag();

    /**
     * 查找所有 dependency
     */
    protected abstract List<Dependency> findAllDependencies(Psi dependenciesTag);

    /**
     * 创建 dependency
     */
    protected abstract void createDependencyTag(Psi dependenciesTag, Starter info);

    /**
     * 查找或创建 boms
     */
    protected abstract Psi findOrCreateBomsTag();

    /**
     * 查找所有 bom
     */
    protected abstract List<Bom> findAllBoms(Psi bomsTag);

    /**
     * 创建 bom
     */
    protected abstract void createBomTag(Psi bomsTag, Bom bom);

    /**
     * 查找或创建 repositories
     */
    protected abstract Psi findOrCreateRepositoriesTag();

    /**
     * 查找所有 repository
     */
    protected abstract List<Repository> findAllRepositories(Psi repositoriesTag);

    /**
     * 创建 repository
     */
    protected abstract void createRepositoryTag(Psi repositoriesTag, Repository repository);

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

    /**
     * 删除 starters，返回无法删除的间接依赖
     */
    public List<Starter> removeStarters(Collection<Starter> dependencies) {
        List<Starter> skipped = new ArrayList<>();
        if (dependencies == null || dependencies.isEmpty()) {
            return skipped;
        }

        Psi dependenciesTag = findDependenciesTag();
        if (dependenciesTag == null) {
            // 没有 dependencies 标签，所有目标都是间接依赖
            skipped.addAll(dependencies);
            return skipped;
        }

        // 按坐标收集所有直接依赖，重复标签也要覆盖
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

    /**
     * 添加 bom
     */
    private void addBoms(List<Bom> boms) {
        if (boms == null || boms.isEmpty()) {
            return;
        }

        Psi bomTag = findOrCreateBomsTag();
        // 去重后新建
        List<Bom> allBoms = findAllBoms(bomTag);
        for (Bom bom : boms) {
            if (!Points.contains(allBoms, bom)) {
                createBomTag(bomTag, bom);
                allBoms.add(bom);
            }
        }
    }

    /**
     * 添加 repositories
     */
    private void addRepositories(Collection<Repository> repositories) {
        if (repositories == null || repositories.isEmpty()) {
            return;
        }

        Psi repositoriesTag = findOrCreateRepositoriesTag();
        List<Repository> allRepos = findAllRepositories(repositoriesTag);
        for (Repository repository : repositories) {
            if (!Points.contains(allRepos, repository)) {
                createRepositoryTag(repositoriesTag, repository);
                allRepos.add(repository);
            }
        }
    }
}
