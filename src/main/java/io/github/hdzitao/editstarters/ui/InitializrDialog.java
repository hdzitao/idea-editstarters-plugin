package io.github.hdzitao.editstarters.ui;

import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.ThrowableComputable;
import com.intellij.ui.CollectionComboBoxModel;
import com.intellij.ui.DocumentAdapter;
import com.intellij.util.containers.ContainerUtil;
import io.github.hdzitao.editstarters.cache.InitializrCache;
import io.github.hdzitao.editstarters.initializr.InitializrRequest;
import io.github.hdzitao.editstarters.initializr.InitializrResult;
import io.github.hdzitao.editstarters.initializr.InitializrService;
import io.github.hdzitao.editstarters.ohub.OHub;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Initializr UI
 *
 * @version 5.0.0
 */
public class InitializrDialog extends DialogWrapper implements FlowDialog {
    private static final Logger LOG = Logger.getInstance(InitializrDialog.class);

    private JPanel contentPane;
    private JTextField urlInput;
    private JCheckBox enableCacheCheckBox;
    private JComboBox<OHub> oHubComboBox;

    private final InitializrRequest request;
    private InitializrResult result;

    private final static Pattern urlCheck = Pattern.compile("^https?://[-a-zA-Z0-9+&@#/%?=~_|!:,.;]*[-a-zA-Z0-9+&@#/%=~_|]");

    public InitializrDialog(InitializrRequest request) {
        super(request.getProject(), true);
        this.request = request;

        setTitle("Spring Initializr Url");

        InitializrCache initializrCache = InitializrCache.getInstance(request.getProject());

        // url
        urlInput.setText(initializrCache.getUrl());
        urlInput.getDocument().addDocumentListener(new DocumentAdapter() {
            @Override
            protected void textChanged(@NotNull DocumentEvent e) {
                setErrorText(null);
            }
        });

        // cache 超15天默认不启动
        long updateTime = initializrCache.getUpdateTime();
        if (updateTime != 0 && System.currentTimeMillis() - updateTime > TimeUnit.DAYS.toMillis(15)) {
            enableCacheCheckBox.setSelected(false);
        }

        // OHub
        OHub[] supportedOHubs = request.getSupportedOHubs();
        if (ArrayUtils.isNotEmpty(supportedOHubs)) {
            oHubComboBox.setModel(new CollectionComboBoxModel<>(
                    Arrays.asList(supportedOHubs), ContainerUtil.find(supportedOHubs, oh ->
                    Objects.equals(initializrCache.getOHubName(), oh.getName()))));
        }

        init();
    }

    @Override
    protected JComponent createCenterPanel() {
        return contentPane;
    }

    @Override
    public @Nullable JComponent getPreferredFocusedComponent() {
        return urlInput;
    }

    @Override
    protected void doOKAction() {
        String url = StringUtils.trim(urlInput.getText());
        if (StringUtils.isNotBlank(url) && urlCheck.matcher(url).matches()) {
            request.setUrl(url);
            request.setEnableCache(enableCacheCheckBox.isSelected());
            request.setSelectedOHub((OHub) oHubComboBox.getSelectedItem());
            super.doOKAction();
        } else {
            setErrorText("Please enter a valid Spring Initializr URL.");
        }
    }

    @Override
    public void show() {
        super.show();
        if (getExitCode() == OK_EXIT_CODE) {
            next();
        }
    }

    @Override
    public void next() {
        // 执行初始化流水线
        try {
            ProgressManager progressManager = ProgressManager.getInstance();
            result = progressManager.runProcessWithProgressSynchronously(
                    (ThrowableComputable<InitializrResult, Exception>) () -> InitializrService.load(request),
                    "Loading " + request.getUrl(), true, request.getProject());
        } catch (Exception e) {
            LOG.warn("Failed to load Spring Initializr metadata from " + request.getUrl(), e);
            String detail = e.getMessage() == null ? "Unknown error" : e.getMessage();
            Messages.showErrorDialog("Initialization failed: " + detail
                    + "\nPlease check the URL and network.", "Initializr Error");
            return;
        }

        SpringBoot springBoot = result == null ? null : result.getSpringBoot();
        if (springBoot == null || springBoot.getModules().isEmpty()) {
            Messages.showErrorDialog("No Spring Boot metadata found for version " + request.getVersion().getOriginalText()
                    + ". Please check the URL or select an OHub source.", "Initializr Error");
            return;
        }

        new EditStartersDialog(request, result).show();
    }
}
