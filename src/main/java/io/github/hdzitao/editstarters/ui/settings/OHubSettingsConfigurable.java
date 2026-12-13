package io.github.hdzitao.editstarters.ui.settings;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.PathManager;
import com.intellij.openapi.fileChooser.FileChooser;
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory;
import com.intellij.openapi.options.ConfigurationException;
import com.intellij.openapi.options.SearchableConfigurable;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.NlsContexts;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.CollectionComboBoxModel;
import com.intellij.ui.ToolbarDecorator;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.table.JBTable;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;
import io.github.hdzitao.editstarters.ohub.CustomVersion;
import io.github.hdzitao.editstarters.ohub.DefaultOHubRepository;
import io.github.hdzitao.editstarters.ohub.OHubSettings;
import io.github.hdzitao.editstarters.ohub.OHubSource;
import io.github.hdzitao.editstarters.ohub.OHubVersion;
import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import io.github.hdzitao.editstarters.ohub.metadata.OHubMetaData;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.TableModelEvent;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Settings > Tools > Edit Starters
 *
 * @version 5.0.0
 */
public class OHubSettingsConfigurable implements SearchableConfigurable {
    private final OHubTableModel sourceModel = new OHubTableModel();
    private final OHubVersionTableModel versionModel = new OHubVersionTableModel();
    private final CustomVersionTableModel customModel = new CustomVersionTableModel();

    private JPanel panel;
    private JTextField urlField;
    private JCheckBox cachedBox;
    private JComboBox<OHubChoice> ohubCombo;
    private JBTable sourceTable;
    private JBTable versionTable;
    private JBTable customTable;
    private JTextField locationField;
    private JBLabel statusLabel;

    @Override
    public @NotNull String getId() {
        return "io.github.hdzitao.editstarters.settings";
    }

    @Override
    public @NotNull @NlsContexts.ConfigurableName String getDisplayName() {
        return "Edit Starters";
    }

    @Override
    public @Nullable Runnable enableSearch(String option) {
        return null;
    }

    @Override
    public @Nullable JComponent createComponent() {
        urlField = new JTextField(30);
        cachedBox = new JCheckBox("Cached");
        ohubCombo = new JComboBox<>();

        sourceTable = new JBTable(sourceModel);
        sourceTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        sourceTable.getColumnModel().getColumn(2).setMaxWidth(JBUI.scale(70));
        sourceTable.getSelectionModel().addListSelectionListener(this::onSourceSelected);
        sourceModel.addTableModelListener(this::onSourceTableChanged);

        versionTable = new JBTable(versionModel);
        versionTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        locationField = new JTextField();
        locationField.setEditable(false);
        locationField.setOpaque(false);
        locationField.setBorder(JBUI.Borders.empty());
        locationField.setColumns(20);
        locationField.setFocusable(false);
        statusLabel = new JBLabel();

        panel = new JPanel(new BorderLayout(0, JBUI.scale(8)));
        panel.add(createFormPanel(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("OHub Sources", createSourcesPanel());
        tabs.addTab("Custom Versions", createCustomPanel());
        panel.add(tabs, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createFormPanel() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(JBUI.Borders.empty(4, 0, 4, 0));

        GridBagConstraints label = new GridBagConstraints();
        label.gridx = 0;
        label.gridy = 0;
        label.anchor = GridBagConstraints.WEST;
        label.insets = JBUI.insets(0, 0, 6, 8);
        form.add(new JLabel("Spring Initializr URL:"), label);

        GridBagConstraints field = new GridBagConstraints();
        field.gridx = 1;
        field.gridy = 0;
        field.gridwidth = 2;
        field.weightx = 1;
        field.fill = GridBagConstraints.HORIZONTAL;
        field.insets = JBUI.insetsBottom(6);
        form.add(urlField, field);

        GridBagConstraints cache = new GridBagConstraints();
        cache.gridx = 0;
        cache.gridy = 1;
        cache.anchor = GridBagConstraints.WEST;
        cache.insets = JBUI.insetsRight(16);
        form.add(cachedBox, cache);

        GridBagConstraints ohubLabel = new GridBagConstraints();
        ohubLabel.gridx = 1;
        ohubLabel.gridy = 1;
        ohubLabel.anchor = GridBagConstraints.WEST;
        ohubLabel.insets = JBUI.insetsRight(4);
        form.add(new JLabel("OHub:"), ohubLabel);

        GridBagConstraints combo = new GridBagConstraints();
        combo.gridx = 2;
        combo.gridy = 1;
        combo.anchor = GridBagConstraints.WEST;
        combo.fill = GridBagConstraints.HORIZONTAL;
        combo.weightx = 1;
        form.add(ohubCombo, combo);
        return form;
    }

    private JPanel createSourcesPanel() {
        ToolbarDecorator decorator = ToolbarDecorator.createDecorator(sourceTable)
                .setAddAction(button -> addSource())
                .setRemoveAction(button -> removeSource())
                .setMoveUpAction(button -> moveSource(-1))
                .setMoveDownAction(button -> moveSource(1))
                .addExtraAction(new AnAction("Restore Defaults", "Restore the default GitHub source",
                        AllIcons.Actions.Rollback) {
                    @Override
                    public void actionPerformed(@NotNull AnActionEvent e) {
                        OHubSettings.getInstance().restoreDefaults();
                        reset();
                    }
                })
                .addExtraAction(new AnAction("Load Versions", "Load metadata_map.json from the selected source",
                        AllIcons.Actions.Refresh) {
                    @Override
                    public void actionPerformed(@NotNull AnActionEvent e) {
                        loadSelectedSource();
                    }
                });

        JPanel detail = new JPanel(new BorderLayout(0, JBUI.scale(4)));
        JPanel detailHeader = new JPanel(new BorderLayout(JBUI.scale(8), 0));
        detailHeader.add(locationField, BorderLayout.CENTER);
        detailHeader.add(statusLabel, BorderLayout.EAST);
        detail.add(detailHeader, BorderLayout.NORTH);

        JScrollPane versionScroll = new JScrollPane(versionTable);
        versionScroll.setPreferredSize(JBUI.size(0, 160));
        detail.add(versionScroll, BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, JBUI.scale(8)));
        content.add(decorator.createPanel(), BorderLayout.CENTER);
        content.add(detail, BorderLayout.SOUTH);
        return content;
    }

    private JPanel createCustomPanel() {
        customTable = new JBTable(customModel);
        customTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        customTable.getColumnModel().getColumn(0).setPreferredWidth(JBUI.scale(120));
        customTable.getColumnModel().getColumn(1).setPreferredWidth(JBUI.scale(160));
        customTable.getColumnModel().getColumn(3).setMaxWidth(JBUI.scale(70));

        ToolbarDecorator decorator = ToolbarDecorator.createDecorator(customTable)
                .setAddAction(button -> addCustomUrl())
                .setAddActionName("Add URL")
                .setRemoveAction(button -> customModel.removeVersion(customTable.getSelectedRow()))
                .setMoveUpAction(button -> moveCustom(-1))
                .setMoveDownAction(button -> moveCustom(1))
                .addExtraAction(new AnAction("Add File...", "Copy a metadata JSON file into the plugin config",
                        AllIcons.Actions.Upload) {
                    @Override
                    public void actionPerformed(@NotNull AnActionEvent e) {
                        addCustomFile();
                    }
                });

        JBLabel hint = new JBLabel("<html>Each row is a named Boot version range backed by one metadata JSON. "
                + "Upload a file or enter an HTTP(S) URL; the first enabled match wins.</html>");
        hint.setBorder(JBUI.Borders.emptyTop(8));

        JPanel panel = new JPanel(new BorderLayout(0, JBUI.scale(4)));
        panel.add(decorator.createPanel(), BorderLayout.CENTER);
        panel.add(hint, BorderLayout.SOUTH);
        return panel;
    }

    private void addCustomUrl() {
        customModel.addVersion(new CustomVersion(UUID.randomUUID().toString(), "Custom version", "", "", true));
        int row = customModel.getRowCount() - 1;
        customTable.setRowSelectionInterval(row, row);
        customTable.editCellAt(row, 1);
        customTable.requestFocusInWindow();
    }

    private void addCustomFile() {
        VirtualFile file = FileChooser.chooseFile(
                FileChooserDescriptorFactory.createSingleFileDescriptor("json"), null, null);
        if (file == null) {
            return;
        }

        try {
            Path dir = PathManager.getConfigDir().resolve("editstarters/custom");
            Files.createDirectories(dir);
            Path target = dir.resolve(UUID.randomUUID() + ".json");
            Files.copy(Path.of(file.getPath()), target, StandardCopyOption.REPLACE_EXISTING);

            customModel.addVersion(new CustomVersion(UUID.randomUUID().toString(),
                    file.getNameWithoutExtension(), "", target.toString(), true));
            int row = customModel.getRowCount() - 1;
            customTable.setRowSelectionInterval(row, row);
            customTable.editCellAt(row, 1);
            customTable.requestFocusInWindow();
        } catch (IOException e) {
            Messages.showErrorDialog(panel, "Failed to copy file: " + e.getMessage(), "Custom Version");
        }
    }

    private void moveCustom(int offset) {
        int row = customTable.getSelectedRow();
        customModel.move(row, offset);
        int target = row + offset;
        if (row >= 0 && target >= 0 && target < customModel.getRowCount()) {
            customTable.setRowSelectionInterval(target, target);
        }
    }

    private void addSource() {
        sourceModel.addSource(new OHubSource(UUID.randomUUID().toString(), "New source", "", true));
        int row = sourceModel.getRowCount() - 1;
        sourceTable.setRowSelectionInterval(row, row);
        refreshOHubCombo(null);
        sourceTable.editCellAt(row, 1);
        sourceTable.requestFocusInWindow();
    }

    private void removeSource() {
        sourceModel.removeSource(sourceTable.getSelectedRow());
        refreshOHubCombo(null);
        refreshDetail();
    }

    private void moveSource(int offset) {
        int row = sourceTable.getSelectedRow();
        sourceModel.move(row, offset);
        int target = row + offset;
        if (row >= 0 && target >= 0 && target < sourceModel.getRowCount()) {
            sourceTable.setRowSelectionInterval(target, target);
        }
        refreshOHubCombo(null);
    }

    private void onSourceSelected(ListSelectionEvent event) {
        if (!event.getValueIsAdjusting()) {
            refreshDetail();
        }
    }

    private void onSourceTableChanged(TableModelEvent event) {
        refreshOHubCombo(selectedOHubId());
        refreshDetail();
    }

    private void refreshOHubCombo(@Nullable String preferredId) {
        if (ohubCombo == null) {
            return;
        }
        String selectedId = preferredId;

        List<OHubChoice> choices = new ArrayList<>();
        choices.add(new OHubChoice(null, "Auto"));
        for (OHubSource source : sourceModel.getSources()) {
            if (source.enabled()) {
                choices.add(new OHubChoice(source.id(), source.name()));
            }
        }

        OHubChoice selected = choices.get(0);
        for (OHubChoice choice : choices) {
            if (choice.id() != null && Objects.equals(choice.id(), selectedId)) {
                selected = choice;
                break;
            }
        }
        ohubCombo.setModel(new CollectionComboBoxModel<>(choices, selected));
    }

    private void refreshDetail() {
        if (sourceTable == null || locationField == null) {
            return;
        }
        int row = sourceTable.getSelectedRow();
        if (row < 0 || row >= sourceModel.getRowCount()) {
            locationField.setText("Select a source to see loaded versions");
            locationField.setToolTipText(null);
            statusLabel.setText("");
            versionModel.setVersions(List.of());
            return;
        }

        OHubSource source = sourceModel.getSource(row);
        locationField.setText("Location: " + source.location());
        locationField.setToolTipText(source.location());
        locationField.setCaretPosition(0);
        versionModel.setVersions(source.versions());

        if (!source.masterEnable()) {
            statusLabel.setText("Disabled by metadata_map");
        } else if (source.versions().isEmpty()) {
            statusLabel.setText("Not loaded");
        } else {
            statusLabel.setText("Loaded " + source.versions().size() + " version(s)");
        }
    }

    private void loadSelectedSource() {
        int row = sourceTable.getSelectedRow();
        if (row < 0) {
            Messages.showInfoMessage(panel, "Select a source first.", "Load OHub");
            return;
        }

        OHubSource source = sourceModel.getSource(row);
        String locationError = OHubSource.validateLocation(source.location());
        if (locationError != null) {
            Messages.showErrorDialog(panel, locationError, "Load OHub");
            return;
        }

        String sourceId = source.id();
        statusLabel.setText("Loading...");

        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
                OHubBootVersion map = new DefaultOHubRepository().loadMap(source);
                List<OHubVersion> versions = new ArrayList<>();
                boolean masterEnable = map == null || map.isMasterEnable();
                if (map != null && map.getMetaDataList() != null) {
                    for (OHubMetaData entry : map.getMetaDataList()) {
                        if (entry == null) {
                            continue;
                        }
                        versions.add(new OHubVersion(entry.getVersionRange(), entry.getMetadataConfig(),
                                entry.isEnable()));
                    }
                }
                long loadedAt = System.currentTimeMillis();

                UIUtil.invokeLaterIfNeeded(() -> {
                    int index = sourceModel.indexOfId(sourceId);
                    if (index >= 0) {
                        sourceModel.updateVersions(index, versions, masterEnable, loadedAt);
                        sourceTable.setRowSelectionInterval(index, index);
                        refreshDetail();
                        statusLabel.setText("Loaded " + versions.size() + " version(s) at "
                                + new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date(loadedAt)));
                    }
                });
            } catch (Exception e) {
                String detail = StringUtils.defaultIfBlank(e.getMessage(), e.getClass().getSimpleName());
                UIUtil.invokeLaterIfNeeded(() -> {
                    statusLabel.setText("Load failed");
                    Messages.showErrorDialog(panel, "Failed to load " + source.location() + ":\n" + detail,
                            "Load OHub");
                });
            }
        });
    }

    private String selectedOHubId() {
        OHubChoice choice = (OHubChoice) ohubCombo.getSelectedItem();
        return choice == null ? null : choice.id();
    }

    @Override
    public boolean isModified() {
        OHubSettings settings = OHubSettings.getInstance();
        return !urlField.getText().trim().equals(settings.getUrl())
                || cachedBox.isSelected() != settings.isEnableCache()
                || !Objects.equals(selectedOHubId(), settings.getSelectedOHubId())
                || !sourceModel.getSources().equals(settings.getSources())
                || !customModel.getVersions().equals(settings.getCustomVersions());
    }

    @Override
    public void apply() throws ConfigurationException {
        String url = urlField.getText().trim();
        String urlError = validateUrl(url);
        if (urlError != null) {
            throw new ConfigurationException(urlError);
        }

        List<OHubSource> sources = sourceModel.getSources();
        for (OHubSource source : sources) {
            if (StringUtils.isBlank(source.name())) {
                throw new ConfigurationException("Source name must not be empty.");
            }
            String error = OHubSource.validateLocation(source.location());
            if (error != null) {
                throw new ConfigurationException(source.name() + ": " + error);
            }
        }

        List<CustomVersion> customVersions = customModel.getVersions();
        for (CustomVersion custom : customVersions) {
            String error = CustomVersion.validate(custom.name(), custom.versionRange(), custom.location());
            if (error != null) {
                throw new ConfigurationException(custom.name() + ": " + error);
            }
        }

        String requested = selectedOHubId();
        boolean requestedPresent = requested != null && sources.stream()
                .anyMatch(source -> source.enabled() && requested.equals(source.id()));
        String selected = requestedPresent ? requested : null;

        OHubSettings settings = OHubSettings.getInstance();
        settings.setSources(sources);
        settings.setSelectedOHubId(selected);
        settings.setCustomVersions(customVersions);
        settings.setUrl(url);
        settings.setEnableCache(cachedBox.isSelected());
    }

    @Override
    public void reset() {
        OHubSettings settings = OHubSettings.getInstance();
        urlField.setText(settings.getUrl());
        cachedBox.setSelected(settings.isEnableCache());
        sourceModel.setSources(settings.getSources());
        customModel.setVersions(settings.getCustomVersions());
        refreshOHubCombo(settings.getSelectedOHubId());
        if (!settings.getSources().isEmpty()) {
            sourceTable.setRowSelectionInterval(0, 0);
        }
        refreshDetail();
    }

    @Override
    public void disposeUIResources() {
        panel = null;
        urlField = null;
        cachedBox = null;
        ohubCombo = null;
        sourceTable = null;
        versionTable = null;
        customTable = null;
        locationField = null;
        statusLabel = null;
    }

    private static @Nullable String validateUrl(String raw) {
        String value = StringUtils.trimToEmpty(raw);
        if (value.isEmpty()) {
            return "Spring Initializr URL must not be empty.";
        }
        try {
            URI uri = URI.create(value);
            String scheme = uri.getScheme();
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                return "Spring Initializr URL must start with http:// or https://";
            }
            if (StringUtils.isBlank(uri.getHost())) {
                return "Invalid Spring Initializr URL: " + value;
            }
        } catch (IllegalArgumentException e) {
            return "Invalid Spring Initializr URL: " + value;
        }
        return null;
    }

    private record OHubChoice(@Nullable String id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }
}
