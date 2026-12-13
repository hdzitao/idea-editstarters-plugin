package io.github.hdzitao.editstarters.ui;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.options.ShowSettingsUtil;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.ThrowableComputable;
import com.intellij.psi.PsiFile;
import io.github.hdzitao.editstarters.buildsystem.BuildSystem;
import io.github.hdzitao.editstarters.cache.InitializrCache;
import io.github.hdzitao.editstarters.initializr.InitializrRequest;
import io.github.hdzitao.editstarters.initializr.InitializrResult;
import io.github.hdzitao.editstarters.initializr.InitializrService;
import io.github.hdzitao.editstarters.ohub.OHubSettings;
import io.github.hdzitao.editstarters.ui.settings.OHubSettingsConfigurable;
import io.github.hdzitao.editstarters.version.Version;
import io.github.hdzitao.editstarters.version.Versions;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.TimeUnit;

/**
 * Edit Starter按钮
 *
 * @version 5.0.0
 */
public abstract class EditStartersButtonAction extends AnAction {
    private static final Logger LOG = Logger.getInstance(EditStartersButtonAction.class);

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
        // 组装参数（全部来自设置）
        OHubSettings settings = OHubSettings.getInstance();
        InitializrCache cache = InitializrCache.getInstance(project);

        boolean enableCache = settings.isEnableCache();
        long updateTime = cache.getUpdateTime();
        if (updateTime != 0 && System.currentTimeMillis() - updateTime > TimeUnit.DAYS.toMillis(15)) {
            enableCache = false;
        }

        InitializrRequest request = new InitializrRequest();
        request.setProject(project);
        request.setBuildSystem(buildSystem);
        request.setVersion(version);
        request.setUrl(settings.getUrl());
        request.setEnableCache(enableCache);
        request.setOhubUrl(settings.getOhubUrl());
        request.setOhubVersions(settings.getEntries());

        // 直接加载，不再弹出 URL 对话框
        InitializrResult result;
        try {
            result = ProgressManager.getInstance().runProcessWithProgressSynchronously(
                    (ThrowableComputable<InitializrResult, Exception>) () -> InitializrService.load(request),
                    "Loading " + request.getUrl(), true, project);
        } catch (Exception ex) {
            LOG.warn("Failed to load Spring Initializr metadata from " + request.getUrl(), ex);
            String detail = StringUtils.defaultIfBlank(ex.getMessage(), ex.getClass().getSimpleName());
            showLoadError(project, "Initialization failed: " + detail
                    + "\nPlease check the Spring Initializr URL and network.");
            return;
        }

        if (result == null || result.getSpringBoot() == null || result.getSpringBoot().getModules().isEmpty()) {
            showLoadError(project, "No Spring Boot metadata found for version " + versionText
                    + ".\nPlease check the Spring Initializr URL or OHub sources.");
            return;
        }

        new EditStartersDialog(request, result).show();
    }

    private static void showLoadError(Project project, String message) {
        int answer = Messages.showOkCancelDialog(project, message, "Initializr Error",
                "Open Settings", "Cancel", Messages.getErrorIcon());
        if (answer == Messages.OK) {
            ShowSettingsUtil.getInstance().showSettingsDialog(project, OHubSettingsConfigurable.class);
        }
    }

    /**
     * 判断按钮是否显示动作
     */
    @Override
    public void update(@NotNull AnActionEvent e) {
        PsiFile data = e.getData(CommonDataKeys.PSI_FILE);
        e.getPresentation().setEnabled(data != null && isMatched(data.getName()));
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
