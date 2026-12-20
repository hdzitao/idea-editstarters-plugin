package io.github.hdzitao.editstarters.springboot;


import io.github.hdzitao.editstarters.dependency.Bom;
import io.github.hdzitao.editstarters.dependency.Dependency;
import io.github.hdzitao.editstarters.dependency.Points;
import io.github.hdzitao.editstarters.dependency.Repository;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * spring boot starter
 *
 * @version 3.2.0
 */
public final class Starter extends Dependency {
    private String id;
    private String name;
    private String description;
    private String versionRange;

    private final List<Repository> repositories = new ArrayList<>();
    private final List<Link> links = new ArrayList<>();
    private final List<Bom> boms = new ArrayList<>();

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getVersionRange() {
        return versionRange;
    }

    public void setVersionRange(String versionRange) {
        this.versionRange = versionRange;
    }

    public List<Repository> getRepositories() {
        return repositories;
    }

    public List<Link> getLinks() {
        return links;
    }

    public void addLink(Link link) {
        if (link != null) {
            links.add(link);
        }
    }

    public Bom getBom() {
        return boms.isEmpty() ? null : boms.get(0);
    }

    public void setBom(Bom bom) {
        boms.clear();
        addBom(bom);
    }

    public List<Bom> getBoms() {
        return boms;
    }

    public void addBom(Bom bom) {
        if (bom != null && !Points.contains(boms, bom)) {
            boms.add(bom);
        }
    }

    public void addRepository(String id, Repository repository) {
        if (repository != null && !Points.contains(repositories, repository)) {
            repository.setId(id);
            repositories.add(repository);
        }
    }

    /**
     * 相等性标识：优先使用 metadata id，缺失时回退到 groupId:artifactId
     */
    private String identity() {
        return StringUtils.isNotBlank(id) ? id : point();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Starter)) return false;
        Starter starter = (Starter) o;
        return Objects.equals(identity(), starter.identity());
    }

    @Override
    public int hashCode() {
        return Objects.hash(identity());
    }

    @Override
    public String toString() {
        return name;
    }
}
