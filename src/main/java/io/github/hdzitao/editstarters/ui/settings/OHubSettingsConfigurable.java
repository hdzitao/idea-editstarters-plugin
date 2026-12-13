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
import com.intellij.ui.ToolbarDecorator;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.table.JBTable;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;
import io.github.hdzitao.editstarters.ohub.DefaultOHubRepository;
import io.github.hdzitao.editstarters.ohub.OHubSettings;
import io.github.hdzitao.editstarters.ohub.OHubVersionEntry;
import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import io.github.hdzitao.editstarters.ohub.metadata.OHubMetaData;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Settings > Tools > Edit Starters
 *
 * @version 5.0.0
 */
public class OHubSettingsConfigurable implements SearchableConfigurable {
    private final OHubEntryTableModel entryModel = new OHubEntryTableModel();

    private JPanel panel;
    private JTextField urlField;
    private JCheckBox cachedBox;
    private JTextField ohubUrlField;
    private JBTable entryTable;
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
        urlField = new JTextField(20);
        cachedBox = new JCheckBox("Cached");
        ohubUrlField = new JTextField(24);
        statusLabel = new JBLabel();

        entryTable = new JBTable(entryModel);
        entryTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        entryTable.getColumnModel().getColumn(3).setMaxWidth(JBUI.scale(80));
        entryTable.getColumnModel().getColumn(4).setMaxWidth(JBUI.scale(70));
        entryTable.getColumnModel().getColumn(0).setPreferredWidth(JBUI.scale(120));
        entryTable.getColumnModel().getColumn(1).setPreferredWidth(JBUI.scale(160));

        panel = new JPanel(new BorderLayout(0, JBUI.scale(8)));
        panel.add(createFormPanel(), BorderLayout.NORTH);
        panel.add(createEntriesPanel(), BorderLayout.CENTER);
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
        field.gridwidth = 3;
        field.weightx = 1;
        field.fill = GridBagConstraints.HORIZONTAL;
        field.insets = JBUI.insetsBottom(6);
        form.add(urlField, field);

        GridBagConstraints cache = new GridBagConstraints();
        cache.gridx = 0;
        cache.gridy = 1;
        cache.gridwidth = 4;
        cache.anchor = GridBagConstraints.WEST;
        cache.insets = JBUI.insetsBottom(6);
        form.add(cachedBox, cache);

        GridBagConstraints ohubLabel = new GridBagConstraints();
        ohubLabel.gridx = 0;
        ohubLabel.gridy = 2;
        ohubLabel.anchor = GridBagConstraints.WEST;
        ohubLabel.insets = JBUI.insetsRight(8);
        form.add(new JLabel("OHub address:"), ohubLabel);

        GridBagConstraints ohubField = new GridBagConstraints();
        ohubField.gridx = 1;
        ohubField.gridy = 2;
        ohubField.gridwidth = 2;
        ohubField.weightx = 1;
        ohubField.fill = GridBagConstraints.HORIZONTAL;
        ohubField.insets = JBUI.insetsRight(4);
        form.add(ohubUrlField, ohubField);

        GridBagConstraints load = new GridBagConstraints();
        load.gridx = 3;
        load.gridy = 2;
        load.anchor = GridBagConstraints.EAST;
        JButton loadButton = new JButton("Load Versions");
        loadButton.addActionListener(e -> loadOfficial());
        form.add(loadButton, load);
        return form;
    }

    private JPanel createEntriesPanel() {
        ToolbarDecorator decorator = ToolbarDecorator.createDecorator(entryTable)
                .setAddAction(button -> addCustomUrl())
                .setAddActionName("Add URL")
                .setRemoveAction(button -> entryModel.removeEntry(entryTable.getSelectedRow()))
                .setMoveUpAction(button -> moveEntry(-1))
                .setMoveDownAction(button -> moveEntry(1))
                .addExtraAction(new AnAction("Add File...", "Copy a metadata JSON file into the plugin config",
                        AllIcons.Actions.Upload) {
                    @Override
                    public void actionPerformed(@NotNull AnActionEvent e) {
                        addCustomFile();
                    }
                });

        JTextArea hint = new JTextArea("Official rows are loaded from the OHub address; custom rows use your own "
                + "range and file/URL. Matching follows the table order.");
        hint.setLineWrap(true);
        hint.setWrapStyleWord(true);
        hint.setEditable(false);
        hint.setOpaque(false);
        hint.setRows(2);
        hint.setColumns(10);
        hint.setBorder(JBUI.Borders.emptyTop(8));

        JPanel content = new JPanel(new BorderLayout(0, JBUI.scale(4)));
        content.add(decorator.createPanel(), BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(JBUI.scale(8), 0));
        footer.add(statusLabel, BorderLayout.WEST);
        footer.add(hint, BorderLayout.CENTER);
        content.add(footer, BorderLayout.SOUTH);
        return content;
    }

    private void loadOfficial() {
        String ohubUrl = ohubUrlField.getText().trim();
        String error = validateOhubUrl(ohubUrl);
        if (error != null) {
            Messages.showErrorDialog(panel, error, "Load OHub");
            return;
        }

        statusLabel.setText("Loading...");
        String mapUrl = OHubVersionEntry.stripTrailingSlash(ohubUrl) + "/metadata_map.json";

        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
                OHubBootVersion map = new DefaultOHubRepository().loadMap(mapUrl);
                List<OHubVersionEntry> official = new ArrayList<>();
                boolean masterEnable = map == null || map.isMasterEnable();
                if (map != null && map.getMetaDataList() != null) {
                    for (OHubMetaData entry : map.getMetaDataList()) {
                        if (entry == null) {
                            continue;
                        }
                        official.add(new OHubVersionEntry(UUID.randomUUID().toString(), "Official",
                                entry.getVersionRange(), entry.getMetadataConfig(), true,
                                masterEnable && entry.isEnable()));
                    }
                }

                UIUtil.invokeLaterIfNeeded(() -> {
                    entryModel.replaceOfficial(official);
                    statusLabel.setText("Loaded " + official.size() + " official version(s)");
                });
            } catch (Exception e) {
                String detail = StringUtils.defaultIfBlank(e.getMessage(), e.getClass().getSimpleName());
                UIUtil.invokeLaterIfNeeded(() -> {
                    statusLabel.setText("Load failed");
                    Messages.showErrorDialog(panel, "Failed to load " + mapUrl + ":\n" + detail, "Load OHub");
                });
            }
        });
    }

    private void addCustomUrl() {
        entryModel.addEntry(new OHubVersionEntry(UUID.randomUUID().toString(), "Custom version", "", "", false, true));
        int row = entryModel.getRowCount() - 1;
        entryTable.setRowSelectionInterval(row, row);
        entryTable.editCellAt(row, 1);
        entryTable.requestFocusInWindow();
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

            entryModel.addEntry(new OHubVersionEntry(UUID.randomUUID().toString(),
                    file.getNameWithoutExtension(), "", target.toString(), false, true));
            int row = entryModel.getRowCount() - 1;
            entryTable.setRowSelectionInterval(row, row);
            entryTable.editCellAt(row, 1);
            entryTable.requestFocusInWindow();
        } catch (IOException e) {
            Messages.showErrorDialog(panel, "Failed to copy file: " + e.getMessage(), "Custom Version");
        }
    }

    private void moveEntry(int offset) {
        int row = entryTable.getSelectedRow();
        entryModel.move(row, offset);
        int target = row + offset;
        if (row >= 0 && target >= 0 && target < entryModel.getRowCount()) {
            entryTable.setRowSelectionInterval(target, target);
        }
    }

    @Override
    public boolean isModified() {
        OHubSettings settings = OHubSettings.getInstance();
        return !urlField.getText().trim().equals(settings.getUrl())
                || cachedBox.isSelected() != settings.isEnableCache()
                || !ohubUrlField.getText().trim().equals(settings.getOhubUrl())
                || !entryModel.getEntries().equals(settings.getEntries());
    }

    @Override
    public void apply() throws ConfigurationException {
        String url = urlField.getText().trim();
        String urlError = validateUrl(url);
        if (urlError != null) {
            throw new ConfigurationException(urlError);
        }

        String ohubUrl = ohubUrlField.getText().trim();
        String ohubError = validateOhubUrl(ohubUrl);
        if (ohubError != null) {
            throw new ConfigurationException(ohubError);
        }

        List<OHubVersionEntry> entries = entryModel.getEntries();
        for (OHubVersionEntry entry : entries) {
            if (entry.official()) {
                String error = OHubVersionEntry.validateOfficial(entry.versionRange(), entry.metadata());
                if (error != null) {
                    throw new ConfigurationException(error);
                }
            } else {
                String error = OHubVersionEntry.validateUser(entry.name(), entry.versionRange(), entry.metadata());
                if (error != null) {
                    throw new ConfigurationException(entry.name() + ": " + error);
                }
            }
        }

        OHubSettings settings = OHubSettings.getInstance();
        settings.setUrl(url);
        settings.setEnableCache(cachedBox.isSelected());
        settings.setOhubUrl(ohubUrl);
        settings.setEntries(entries);
    }

    @Override
    public void reset() {
        OHubSettings settings = OHubSettings.getInstance();
        urlField.setText(settings.getUrl());
        cachedBox.setSelected(settings.isEnableCache());
        ohubUrlField.setText(settings.getOhubUrl());
        entryModel.setEntries(settings.getEntries());
        statusLabel.setText(settings.getEntries().isEmpty() ? "Not loaded" : "");
    }

    @Override
    public void disposeUIResources() {
        panel = null;
        urlField = null;
        cachedBox = null;
        ohubUrlField = null;
        entryTable = null;
        statusLabel = null;
    }

    private static @Nullable String validateUrl(String raw) {
        return validateHttpUrl(raw, "Spring Initializr URL");
    }

    private static @Nullable String validateOhubUrl(String raw) {
        String value = StringUtils.trimToEmpty(raw);
        if (value.isEmpty()) {
            return "OHub address must not be empty.";
        }
        if (value.startsWith("http://") || value.startsWith("https://")) {
            return validateHttpUrl(value, "OHub address");
        }
        try {
            Path path = value.startsWith("file:") ? Paths.get(URI.create(value)) : Paths.get(value);
            if (!path.isAbsolute()) {
                return "OHub address must be an http(s) URL or an absolute path.";
            }
        } catch (RuntimeException e) {
            return "Invalid OHub address: " + value;
        }
        return null;
    }

    private static @Nullable String validateHttpUrl(String raw, String label) {
        String value = StringUtils.trimToEmpty(raw);
        if (value.isEmpty()) {
            return label + " must not be empty.";
        }
        try {
            URI uri = URI.create(value);
            String scheme = uri.getScheme();
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                return label + " must start with http:// or https://";
            }
            if (StringUtils.isBlank(uri.getHost())) {
                return "Invalid " + label + ": " + value;
            }
        } catch (IllegalArgumentException e) {
            return "Invalid " + label + ": " + value;
        }
        return null;
    }
}
