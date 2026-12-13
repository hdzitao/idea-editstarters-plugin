package io.github.hdzitao.editstarters.buildsystem.gradle;

import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.externalSystem.model.DataNode;
import com.intellij.openapi.externalSystem.model.ProjectKeys;
import com.intellij.openapi.externalSystem.model.ProjectSystemId;
import com.intellij.openapi.externalSystem.model.project.LibraryData;
import com.intellij.openapi.externalSystem.model.project.ProjectData;
import com.intellij.openapi.externalSystem.util.ExternalSystemApiUtil;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiFile;
import io.github.hdzitao.editstarters.buildsystem.BuildSystem;
import io.github.hdzitao.editstarters.dependency.Dependency;
import org.jetbrains.kotlin.psi.KtFile;
import org.jetbrains.plugins.gradle.util.GradleConstants;
import org.jetbrains.plugins.groovy.lang.psi.GroovyFile;

import java.lang.reflect.Method;
import java.util.List;
import java.util.stream.Collectors;

/**
 * gradle构建系统
 *
 * @version 3.2.0
 */
public class GradleBuildSystem extends BuildSystem {

    private GradleBuildSystem(AbstractBuildGradle<?> buildGradle, List<Dependency> dependencies) {
        super(buildGradle, dependencies);
    }

    /**
     * 根据文件名构建gradle build system
     */
    public static GradleBuildSystem from(DataContext context) {
        PsiFile psiFile = context.getData(CommonDataKeys.PSI_FILE);
        Project project = context.getData(CommonDataKeys.PROJECT);
        if (psiFile == null || project == null) {
            throw new IllegalStateException("Project is not available.");
        }

        String name = psiFile.getName();
        AbstractBuildGradle<?> buildGradle;
        if (GradleConstants.DEFAULT_SCRIPT_NAME.equals(name)) {
            if (!(psiFile instanceof GroovyFile)) {
                throw new IllegalStateException("Not a Groovy build file.");
            }
            buildGradle = new BuildGradle(project, (GroovyFile) psiFile);
        } else if (GradleConstants.KOTLIN_DSL_SCRIPT_NAME.equals(name)) {
            if (!(psiFile instanceof KtFile)) {
                throw new IllegalStateException("Not a Kotlin build script.");
            }
            buildGradle = new BuildGradleKts(project, (KtFile) psiFile);
        } else {
            throw new UnsupportedOperationException("Not support extension!");
        }

        String basePath = project.getBasePath();
        if (basePath == null) {
            throw new IllegalStateException("Project base path is not available.");
        }
        DataNode<ProjectData> projectData = findProjectNode(project, basePath);
        if (projectData == null) {
            throw new IllegalStateException("Gradle project model is not available. Please reload the Gradle project.");
        }
        List<Dependency> dependencies = projectData.getChildren().stream()
                .filter(node -> ProjectKeys.LIBRARY.equals(node.getKey()))
                .map(node -> (LibraryData) node.getData())
                .map(lib -> new Dependency(lib.getGroupId(), lib.getArtifactId(), lib.getVersion()))
                .collect(Collectors.toList());

        return new GradleBuildSystem(buildGradle, dependencies);
    }

    /**
     * 2020.1 只有 findProjectData，新版只有 findProjectNode；反射兼容两端。
     */
    private static DataNode<ProjectData> findProjectNode(Project project, String basePath) {
        try {
            Method method;
            try {
                method = ExternalSystemApiUtil.class.getMethod("findProjectNode",
                        Project.class, ProjectSystemId.class, String.class);
            } catch (NoSuchMethodException e) {
                method = ExternalSystemApiUtil.class.getMethod("findProjectData",
                        Project.class, ProjectSystemId.class, String.class);
            }
            @SuppressWarnings("unchecked")
            DataNode<ProjectData> node = (DataNode<ProjectData>) method.invoke(
                    null, project, GradleConstants.SYSTEM_ID, basePath);
            return node;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Gradle project model is not available.", e);
        }
    }
}