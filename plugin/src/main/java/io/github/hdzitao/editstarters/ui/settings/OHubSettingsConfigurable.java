package io.github.hdzitao.editstarters.ui.settings;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.PathManager;
import com.intellij.openapi.options.ConfigurationException;
import com.intellij.openapi.options.SearchableConfigurable;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.NlsContexts;
import com.intellij.ui.DocumentAdapter;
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
import javax.swing.event.DocumentEvent;
import java.awt.*;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.List;

/**
 * Settings > Tools > Edit Starters
 *
 * @version 5.0.0
 */
public class OHubSettingsConfigurable implements SearchableConfigurable {
    private final OHubEntryTableModel entryModel = new OHubEntryTableModel();
    private final Set<Path> pendingDeletedFiles = new LinkedHashSet<>();

    private JPanel panel;
    private JTextField urlField;
    private JCheckBox cachedBox;
    private JTextField ohubUrlField;
    private JBTable entryTable;
    private JBLabel statusLabel;
    private boolean updating;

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
        ohubUrlField.getDocument().addDocumentListener(new DocumentAdapter() {
            @Override
            protected void textChanged(@NotNull DocumentEvent e) {
                // 地址变了，之前加载的 Official 行不再有效
                if (!updating) {
                    entryModel.removeOfficial();
                }
            }
        });
        urlField.setPreferredSize(new Dimension(JBUI.scale(220), urlField.getPreferredSize().height));
        ohubUrlField.setPreferredSize(new Dimension(JBUI.scale(320), ohubUrlField.getPreferredSize().height));
        urlField.setMinimumSize(new Dimension(0, urlField.getPreferredSize().height));
        ohubUrlField.setMinimumSize(new Dimension(0, ohubUrlField.getPreferredSize().height));
        statusLabel = new JBLabel();
        statusLabel.setPreferredSize(new Dimension(JBUI.scale(220), statusLabel.getPreferredSize().height));
        statusLabel.setMinimumSize(new Dimension(0, 0));

        entryTable = new JBTable(entryModel);
        entryTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        entryTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        entryTable.getColumnModel().getColumn(3).setMaxWidth(JBUI.scale(80));
        entryTable.getColumnModel().getColumn(4).setMaxWidth(JBUI.scale(70));
        entryTable.getColumnModel().getColumn(0).setPreferredWidth(JBUI.scale(120));
        entryTable.getColumnModel().getColumn(1).setPreferredWidth(JBUI.scale(160));

        panel = new JPanel(new BorderLayout(0, JBUI.scale(8)));
        panel.setPreferredSize(new Dimension(JBUI.scale(620), JBUI.scale(460)));
        panel.setMinimumSize(new Dimension(JBUI.scale(480), JBUI.scale(320)));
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
        field.weightx = 1;
        field.fill = GridBagConstraints.HORIZONTAL;
        field.insets = JBUI.insetsBottom(6);
        form.add(urlField, field);

        GridBagConstraints cache = new GridBagConstraints();
        cache.gridx = 2;
        cache.gridy = 0;
        cache.anchor = GridBagConstraints.WEST;
        cache.insets = JBUI.insets(0, 8, 6, 0);
        form.add(cachedBox, cache);

        GridBagConstraints ohubLabel = new GridBagConstraints();
        ohubLabel.gridx = 0;
        ohubLabel.gridy = 1;
        ohubLabel.anchor = GridBagConstraints.WEST;
        ohubLabel.insets = JBUI.insetsRight(8);
        form.add(new JLabel("OHub Address:"), ohubLabel);

        GridBagConstraints ohubField = new GridBagConstraints();
        ohubField.gridx = 1;
        ohubField.gridy = 1;
        ohubField.weightx = 1;
        ohubField.fill = GridBagConstraints.HORIZONTAL;
        form.add(ohubUrlField, ohubField);

        GridBagConstraints load = new GridBagConstraints();
        load.gridx = 2;
        load.gridy = 1;
        load.anchor = GridBagConstraints.WEST;
        load.insets = JBUI.insets(0, 8, 0, 0);
        JButton loadButton = new JButton("Load Versions");
        loadButton.addActionListener(e -> loadOfficial());
        form.add(loadButton, load);
        return form;
    }

    private JPanel createEntriesPanel() {
        ToolbarDecorator decorator = ToolbarDecorator.createDecorator(entryTable)
                .setAddAction(button -> addCustomEntry())
                .setAddActionName("Add Custom...")
                .setRemoveAction(button -> removeEntry())
                .setMoveUpAction(button -> moveEntry(-1))
                .setMoveDownAction(button -> moveEntry(1))
                .addExtraAction(new AnAction("Move to Top", "Move the selected entry to the top",
                        AllIcons.Actions.Upload) {
                    @Override
                    public void actionPerformed(@NotNull AnActionEvent e) {
                        moveEntryToTop();
                    }
                });

        JPanel content = new JPanel(new BorderLayout(0, JBUI.scale(4)));
        JPanel decorated = decorator.createPanel();
        JPanel tableHolder = new JPanel(new BorderLayout());
        tableHolder.setPreferredSize(JBUI.size(400, 200));
        tableHolder.setMinimumSize(new Dimension(0, 120));
        tableHolder.add(decorated, BorderLayout.CENTER);
        content.add(tableHolder, BorderLayout.CENTER);

        statusLabel.setBorder(JBUI.Borders.emptyTop(8));
        content.add(statusLabel, BorderLayout.SOUTH);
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
        String loadUrl = ohubUrl;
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
                        String id = "official:" + entry.getMetadataConfig() + "#" + entry.getVersionRange();
                        official.add(new OHubVersionEntry(id, "Official",
                                entry.getVersionRange(), entry.getMetadataConfig(), true,
                                masterEnable && entry.isEnable()));
                    }
                }

                UIUtil.invokeLaterIfNeeded(() -> {
                    if (panel == null) {
                        return;
                    }
                    if (!loadUrl.equals(ohubUrlField.getText().trim())) {
                        statusLabel.setText("OHub Address changed; load again");
                        return;
                    }
                    entryModel.replaceOfficial(official);
                    statusLabel.setText("Loaded " + official.size() + " official version(s)");
                });
            } catch (Exception e) {
                String detail = StringUtils.defaultIfBlank(e.getMessage(), e.getClass().getSimpleName());
                UIUtil.invokeLaterIfNeeded(() -> {
                    if (panel == null) {
                        return;
                    }
                    statusLabel.setText("Load failed");
                    Messages.showErrorDialog(panel, "Failed to load " + mapUrl + ":\n" + detail, "Load OHub");
                });
            }
        });
    }

    private void removeEntry() {
        int row = entryTable.getSelectedRow();
        if (row < 0) {
            return;
        }

        OHubVersionEntry entry = entryModel.getEntry(row);
        entryModel.removeEntry(row);
        Path managedFile = managedCustomFile(PathManager.getConfigDir(), entry);
        if (managedFile != null) {
            pendingDeletedFiles.add(managedFile);
        }
    }

    static @Nullable Path managedCustomFile(Path configDir, OHubVersionEntry entry) {
        if (configDir == null || entry == null || entry.official() || StringUtils.isBlank(entry.metadata())) {
            return null;
        }
        try {
            Path base = configDir.resolve("editstarters/custom").toAbsolutePath().normalize();
            Path file = OHubVersionEntry.toPath(entry.metadata());
            return file.startsWith(base) ? file : null;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    static void deleteUnreferencedFiles(Path configDir, Collection<Path> pendingFiles,
                                        Collection<OHubVersionEntry> finalEntries) {
        if (configDir == null || pendingFiles == null || pendingFiles.isEmpty()) {
            return;
        }

        Set<Path> referenced = new HashSet<>();
        if (finalEntries != null) {
            for (OHubVersionEntry entry : finalEntries) {
                Path managedFile = managedCustomFile(configDir, entry);
                if (managedFile != null) {
                    referenced.add(managedFile);
                }
            }
        }

        Path base = configDir.resolve("editstarters/custom").toAbsolutePath().normalize();
        for (Path pendingFile : pendingFiles) {
            if (pendingFile == null) {
                continue;
            }
            Path file = pendingFile.toAbsolutePath().normalize();
            if (!file.startsWith(base) || referenced.contains(file)) {
                continue;
            }
            try {
                if (Files.isRegularFile(file)) {
                    Files.deleteIfExists(file);
                }
            } catch (IOException ignored) {
                // Cleanup failure must not block saving settings.
            }
        }
    }

    private void addCustomEntry() {
        CustomVersionDialog dialog = new CustomVersionDialog();
        if (!dialog.showAndGet() || dialog.getEntry() == null) {
            return;
        }

        entryModel.addEntryAt(0, dialog.getEntry());
        entryTable.setRowSelectionInterval(0, 0);
        entryTable.requestFocusInWindow();
    }

    private void moveEntry(int offset) {
        int row = entryTable.getSelectedRow();
        entryModel.move(row, offset);
        int target = row + offset;
        if (row >= 0 && target >= 0 && target < entryModel.getRowCount()) {
            entryTable.setRowSelectionInterval(target, target);
        }
    }

    private void moveEntryToTop() {
        int row = entryTable.getSelectedRow();
        if (row <= 0) {
            return;
        }
        entryModel.moveToTop(row);
        entryTable.setRowSelectionInterval(0, 0);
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
            if (!entry.enabled()) {
                continue;
            }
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
        deleteUnreferencedFiles(PathManager.getConfigDir(), pendingDeletedFiles, entries);
        pendingDeletedFiles.clear();
    }

    @Override
    public void reset() {
        pendingDeletedFiles.clear();
        OHubSettings settings = OHubSettings.getInstance();
        urlField.setText(settings.getUrl());
        cachedBox.setSelected(settings.isEnableCache());
        updating = true;
        ohubUrlField.setText(settings.getOhubUrl());
        updating = false;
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
        pendingDeletedFiles.clear();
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
            return "Invalid OHub Address: " + value;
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
