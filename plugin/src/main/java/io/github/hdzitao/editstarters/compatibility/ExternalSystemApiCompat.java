package io.github.hdzitao.editstarters.compatibility;

import com.intellij.openapi.externalSystem.model.DataNode;
import com.intellij.openapi.externalSystem.model.ProjectSystemId;
import com.intellij.openapi.externalSystem.model.project.ProjectData;
import com.intellij.openapi.externalSystem.util.ExternalSystemApiUtil;
import com.intellij.openapi.project.Project;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * 跨版本兼容 ExternalSystemApiUtil 的项目模型查询。
 * <p>
 * 2020.1（build 201）只有 {@code findProjectData}，较新版本改为 {@code findProjectNode}；
 * 两者签名和返回类型一致，这里在类加载时选一个可用的方法缓存起来。
 *
 * @version 5.0.0
 */
public final class ExternalSystemApiCompat {
    private static final Method FIND_PROJECT_NODE = resolveFindProjectNode();

    private ExternalSystemApiCompat() {
    }

    public static DataNode<ProjectData> findProjectNode(Project project, ProjectSystemId systemId, String projectPath) {
        try {
            @SuppressWarnings("unchecked")
            DataNode<ProjectData> node = (DataNode<ProjectData>) FIND_PROJECT_NODE.invoke(
                    null, project, systemId, projectPath);
            return node;
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            if (cause instanceof Error) {
                throw (Error) cause;
            }
            throw new IllegalStateException("Cannot read the external system project model.", cause);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot access the external system project model API.", e);
        }
    }

    private static Method resolveFindProjectNode() {
        for (String name : new String[]{"findProjectNode", "findProjectData"}) {
            try {
                return ExternalSystemApiUtil.class.getMethod(
                        name, Project.class, ProjectSystemId.class, String.class);
            } catch (NoSuchMethodException ignored) {
                // 换下一个候选
            }
        }
        throw new IllegalStateException(
                "Neither ExternalSystemApiUtil.findProjectNode nor findProjectData is available.");
    }
}
