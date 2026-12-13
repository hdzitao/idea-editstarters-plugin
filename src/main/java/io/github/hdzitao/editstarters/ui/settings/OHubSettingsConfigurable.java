package io.github.hdzitao.editstarters.ui.settings;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.options.ConfigurationException;
import com.intellij.openapi.options.SearchableConfigurable;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.NlsContexts;
import com.intellij.ui.CollectionComboBoxModel;
import com.intellij.ui.ToolbarDecorator;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.table.JBTable;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;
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
import java.net.URI;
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

    private JPanel panel;
    private JTextField urlField;
    private JCheckBox cachedBox;
    private JComboBox<OHubChoice> ohubCombo;
    private JBTable sourceTable;
    private JBTable versionTable;
    private JBLabel locationLabel;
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
        urlField = new JTextField();
        cachedBox = new JCheckBox("Cached");
        ohubCombo = new JComboBox<>();

        sourceTable = new JBTable(sourceModel);
        sourceTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        sourceTable.getColumnModel().getColumn(2).setMaxWidth(JBUI.scale(70));
        sourceTable.getSelectionModel().addListSelectionListener(this::onSourceSelected);
        sourceModel.addTableModelListener(this::onSourceTableChanged);

        versionTable = new JBTable(versionModel);
        versionTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        locationLabel = new JBLabel();
        statusLabel = new JBLabel();

        panel = new JPanel(new BorderLayout(0, JBUI.scale(8)));
        panel.add(createFormPanel(), BorderLayout.NORTH);
        panel.add(createSourcesPanel(), BorderLayout.CENTER);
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
        detailHeader.add(locationLabel, BorderLayout.CENTER);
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
        if (sourceTable == null || locationLabel == null) {
            return;
        }
        int row = sourceTable.getSelectedRow();
        if (row < 0 || row >= sourceModel.getRowCount()) {
            locationLabel.setText("Select a source to see loaded versions");
            locationLabel.setToolTipText(null);
            statusLabel.setText("");
            versionModel.setVersions(List.of());
            return;
        }

        OHubSource source = sourceModel.getSource(row);
        locationLabel.setText("Location: " + source.location());
        locationLabel.setToolTipText(source.location());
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
                || !sourceModel.getSources().equals(settings.getSources());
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

        String requested = selectedOHubId();
        boolean requestedPresent = requested != null && sources.stream()
                .anyMatch(source -> source.enabled() && requested.equals(source.id()));
        String selected = requestedPresent ? requested : null;

        OHubSettings settings = OHubSettings.getInstance();
        settings.setSources(sources);
        settings.setSelectedOHubId(selected);
        settings.setUrl(url);
        settings.setEnableCache(cachedBox.isSelected());
    }

    @Override
    public void reset() {
        OHubSettings settings = OHubSettings.getInstance();
        urlField.setText(settings.getUrl());
        cachedBox.setSelected(settings.isEnableCache());
        sourceModel.setSources(settings.getSources());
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
        locationLabel = null;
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
