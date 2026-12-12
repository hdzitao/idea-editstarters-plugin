package io.github.hdzitao.editstarters.ui;

import com.intellij.openapi.actionSystem.*;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.psi.PsiFile;
import io.github.hdzitao.editstarters.buildsystem.BuildSystem;
import io.github.hdzitao.editstarters.initializr.*;
import io.github.hdzitao.editstarters.ohub.GitHub;
import io.github.hdzitao.editstarters.ohub.Gitee;
import io.github.hdzitao.editstarters.ohub.OHub;
import io.github.hdzitao.editstarters.version.Version;
import io.github.hdzitao.editstarters.version.Versions;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;

/**
 * Edit Starter按钮
 *
 * @version 3.2.0
 */
public abstract class EditStartersButtonAction extends AnAction {

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        // 构建系统
        BuildSystem buildSystem;
        try {
            buildSystem = newBuildSystem(e.getDataContext());
        } catch (Exception ex) {
            Messages.showErrorDialog("Failed to read the build file: " + ex.getMessage(), "Edit Starters Error");
            return;
        }
        if (buildSystem == null) {
            Messages.showErrorDialog("Failed to read the build file.", "Edit Starters Error");
            return;
        }
        // 检查Spring boot
        if (!buildSystem.isSpringBootProject()) {
            Messages.showErrorDialog("Not a spring boot project!", "Edit Starters Error");
            return;
        }
        // project
        Project project = e.getProject();
        if (project == null) {
            Messages.showErrorDialog("Project is not available.", "Edit Starters Error");
            return;
        }
        // spring boot version
        String versionText = buildSystem.getSpringbootDependency().getVersion();
        if (StringUtils.isBlank(versionText)) {
            Messages.showErrorDialog("Cannot determine the Spring Boot version from the project.", "Edit Starters Error");
            return;
        }
        Version version;
        try {
            version = Versions.parse(versionText);
        } catch (Exception ex) {
            Messages.showErrorDialog("Unsupported Spring Boot version: " + versionText, "Edit Starters Error");
            return;
        }
        // 组装参数
        InitializrRequest request = new InitializrRequest();
        request.setProject(project);
        request.setBuildSystem(buildSystem);
        request.setVersion(version);
        request.setSupportedOHubs(new OHub[]{
                new GitHub(),
                new Gitee(),
        });
        request.setChain(new InitializrChain(
                new CacheInitializr(),
                new StartSpringInitializr(),
                new OHubInitializr()
        ));
        // 组装返回
        InitializrResponse response = new InitializrResponse();

        // 显示对话框
        InitializrDialog initializrDialog = new InitializrDialog(request, response);
        initializrDialog.show();
    }

    /**
     * 判断按钮是否显示动作
     */
    @Override
    public void update(@NotNull AnActionEvent e) {
        PsiFile data = e.getData(CommonDataKeys.PSI_FILE);
        e.getPresentation().setEnabled(data != null && isMatched(data.getName()));
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    /**
     * 判断文件名是否符合构建工具的要求
     */
    protected abstract boolean isMatched(String name);

    /**
     * new一个BuildSystem
     */
    protected abstract BuildSystem newBuildSystem(DataContext dataContext);
}
