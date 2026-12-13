package io.github.hdzitao.editstarters.ui;

import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.ThrowableComputable;
import com.intellij.ui.CollectionComboBoxModel;
import com.intellij.ui.DocumentAdapter;
import com.intellij.util.ui.JBUI;
import io.github.hdzitao.editstarters.cache.InitializrCache;
import io.github.hdzitao.editstarters.initializr.InitializrRequest;
import io.github.hdzitao.editstarters.initializr.InitializrResult;
import io.github.hdzitao.editstarters.initializr.InitializrService;
import io.github.hdzitao.editstarters.ohub.OHubSource;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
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

    private final JPanel contentPane;
    private final JTextField urlInput = new JTextField(36);
    private final JCheckBox enableCacheCheckBox = new JCheckBox("Cached", true);
    private final JComboBox<OHubSelection> oHubComboBox = new JComboBox<>();

    private final InitializrRequest request;
    private InitializrResult result;

    private final static Pattern urlCheck = Pattern.compile("^https?://[-a-zA-Z0-9+&@#/%?=~_|!:,.;]*[-a-zA-Z0-9+&@#/%=~_|]");

    public InitializrDialog(InitializrRequest request) {
        super(request.getProject(), true);
        this.request = request;
        this.contentPane = buildContentPane();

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
        List<OHubSource> supportedOHubs = request.getSupportedOHubs();
        if (!supportedOHubs.isEmpty()) {
            List<OHubSelection> selections = new ArrayList<>();
            selections.add(new OHubSelection(null));
            for (OHubSource source : supportedOHubs) {
                selections.add(new OHubSelection(source));
            }

            String cachedOHubId = initializrCache.getOHubId();
            OHubSelection selected = selections.get(0);
            for (OHubSelection selection : selections) {
                if (selection.source() != null && Objects.equals(cachedOHubId, selection.source().id())) {
                    selected = selection;
                    break;
                }
            }
            oHubComboBox.setModel(new CollectionComboBoxModel<>(selections, selected));
        } else {
            oHubComboBox.setEnabled(false);
            oHubComboBox.setToolTipText("Configure OHub sources in Settings > Tools > Edit Starters");
        }

        init();
    }

    private JPanel buildContentPane() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(JBUI.Borders.empty(10));

        GridBagConstraints label = new GridBagConstraints();
        label.gridx = 0;
        label.gridy = 0;
        label.anchor = GridBagConstraints.WEST;
        label.insets = JBUI.insetsRight(8);
        panel.add(new JLabel("URL:"), label);

        GridBagConstraints field = new GridBagConstraints();
        field.gridx = 1;
        field.gridy = 0;
        field.weightx = 1;
        field.fill = GridBagConstraints.HORIZONTAL;
        panel.add(urlInput, field);

        GridBagConstraints options = new GridBagConstraints();
        options.gridx = 0;
        options.gridy = 1;
        options.gridwidth = 2;
        options.weightx = 1;
        options.insets = JBUI.insetsTop(8);
        options.fill = GridBagConstraints.HORIZONTAL;
        panel.add(createOptionsBar(), options);

        return panel;
    }

    private JPanel createOptionsBar() {
        enableCacheCheckBox.setHorizontalAlignment(SwingConstants.LEFT);

        JPanel bar = new JPanel(new GridBagLayout());

        GridBagConstraints cache = new GridBagConstraints();
        cache.gridx = 0;
        cache.gridy = 0;
        cache.anchor = GridBagConstraints.WEST;
        bar.add(enableCacheCheckBox, cache);

        GridBagConstraints label = new GridBagConstraints();
        label.gridx = 1;
        label.gridy = 0;
        label.anchor = GridBagConstraints.WEST;
        label.insets = JBUI.insets(0, 8, 0, 4);
        bar.add(new JLabel("OHub:"), label);

        GridBagConstraints combo = new GridBagConstraints();
        combo.gridx = 2;
        combo.gridy = 0;
        combo.anchor = GridBagConstraints.WEST;
        bar.add(oHubComboBox, combo);

        GridBagConstraints filler = new GridBagConstraints();
        filler.gridx = 3;
        filler.gridy = 0;
        filler.weightx = 1;
        filler.fill = GridBagConstraints.HORIZONTAL;
        bar.add(new JPanel(), filler);

        return bar;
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
            OHubSelection selection = (OHubSelection) oHubComboBox.getSelectedItem();
            request.setSelectedOHubId(selection == null || selection.source() == null
                    ? null : selection.source().id());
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

    private record OHubSelection(@Nullable OHubSource source) {
        @Override
        public String toString() {
            return source == null ? "Auto" : source.name();
        }
    }
}
