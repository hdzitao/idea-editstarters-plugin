package io.github.hdzitao.editstarters.buildsystem;

import com.intellij.psi.PsiElement;
import io.github.hdzitao.editstarters.dependency.Bom;
import io.github.hdzitao.editstarters.dependency.Dependency;
import io.github.hdzitao.editstarters.dependency.Repository;
import io.github.hdzitao.editstarters.springboot.Starter;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class ProjectFileTest {
    @Test
    public void createsAllBomsDeclaredByAddedStarter() {
        Starter starter = new Starter();
        starter.setGroupId("org.springframework.boot");
        starter.setArtifactId("spring-boot-starter-web");
        starter.addBom(new Bom("com.example", "composite-bom", "1.0.0"));
        starter.addBom(new Bom("com.example", "base-bom", "2.0.0"));

        RecordingProjectFile projectFile = new RecordingProjectFile();
        projectFile.addStarters(Collections.singletonList(starter));

        assertEquals(Arrays.asList("com.example:composite-bom", "com.example:base-bom"),
                Arrays.asList(projectFile.createdBoms.get(0).point(), projectFile.createdBoms.get(1).point()));
    }

    private static final class RecordingProjectFile extends ProjectFile<PsiElement> {
        private final List<Bom> createdBoms = new ArrayList<>();

        @Override
        protected PsiElement findOrCreateDependenciesTag() {
            return null;
        }

        @Override
        protected PsiElement findDependenciesTag() {
            return null;
        }

        @Override
        protected List<Dependency> findAllDependencies(PsiElement dependenciesTag) {
            return Collections.emptyList();
        }

        @Override
        protected void createDependencyTag(PsiElement dependenciesTag, Starter info) {
        }

        @Override
        protected PsiElement findOrCreateBomsTag() {
            return null;
        }

        @Override
        protected List<Bom> findAllBoms(PsiElement bomsTag) {
            return new ArrayList<>();
        }

        @Override
        protected void createBomTag(PsiElement bomsTag, Bom bom) {
            createdBoms.add(bom);
        }

        @Override
        protected PsiElement findOrCreateRepositoriesTag() {
            return null;
        }

        @Override
        protected List<Repository> findAllRepositories(PsiElement repositoriesTag) {
            return Collections.emptyList();
        }

        @Override
        protected void createRepositoryTag(PsiElement repositoriesTag, Repository repository) {
        }
    }
}
