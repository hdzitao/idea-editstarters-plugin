package io.github.hdzitao.editstarters.ui.settings;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.options.ConfigurationException;
import com.intellij.openapi.options.SearchableConfigurable;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.NlsContexts;
import com.intellij.ui.ToolbarDecorator;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.table.JBTable;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;
import io.github.hdzitao.editstarters.ohub.DefaultOHubRepository;
import io.github.hdzitao.editstarters.ohub.OHubSettings;
import io.github.hdzitao.editstarters.ohub.OHubSource;
import io.github.hdzitao.editstarters.ohub.metadata.OHubBootVersion;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.util.List;
import java.util.UUID;

/**
 * Settings > Tools > Edit Starters
 *
 * @version 5.0.0
 */
public class OHubSettingsConfigurable implements SearchableConfigurable {
    private final OHubTableModel model = new OHubTableModel();

    private JPanel panel;
    private JBTable table;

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
        table = new JBTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(2).setMaxWidth(JBUI.scale(70));

        ToolbarDecorator decorator = ToolbarDecorator.createDecorator(table)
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
                .addExtraAction(new AnAction("Test", "Load metadata_map.json from the selected source",
                        AllIcons.Actions.Execute) {
                    @Override
                    public void actionPerformed(@NotNull AnActionEvent e) {
                        testSelected();
                    }
                });

        JBLabel hint = new JBLabel("<html>GitHub is only a default entry: rename it, disable it, delete it, "
                + "or add your own HTTP(S) URL or local metadata directory.</html>");
        hint.setBorder(JBUI.Borders.emptyBottom(8));

        panel = new JPanel(new BorderLayout());
        panel.add(hint, BorderLayout.NORTH);
        panel.add(decorator.createPanel(), BorderLayout.CENTER);
        return panel;
    }

    private void addSource() {
        model.addSource(new OHubSource(UUID.randomUUID().toString(), "New source", "", true));
        int row = model.getRowCount() - 1;
        table.setRowSelectionInterval(row, row);
        table.editCellAt(row, 1);
        table.requestFocusInWindow();
    }

    private void removeSource() {
        model.removeSource(table.getSelectedRow());
    }

    private void moveSource(int offset) {
        int row = table.getSelectedRow();
        model.move(row, offset);
        int target = row + offset;
        if (row >= 0 && target >= 0 && target < model.getRowCount()) {
            table.setRowSelectionInterval(target, target);
        }
    }

    private void testSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Messages.showInfoMessage(panel, "Select a source first.", "OHub Test");
            return;
        }

        OHubSource source = model.getSource(row);
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
                OHubBootVersion map = new DefaultOHubRepository().loadMap(source);
                int ranges = map == null || map.getMetaDataList() == null ? 0 : map.getMetaDataList().size();
                UIUtil.invokeLaterIfNeeded(() -> Messages.showInfoMessage(panel,
                        "Loaded " + ranges + " version range(s) from " + source.name(), "OHub Test"));
            } catch (Exception e) {
                String detail = StringUtils.defaultIfBlank(e.getMessage(), e.getClass().getSimpleName());
                UIUtil.invokeLaterIfNeeded(() -> Messages.showErrorDialog(panel,
                        "Failed to load " + source.location() + ":\n" + detail, "OHub Test"));
            }
        });
    }

    @Override
    public boolean isModified() {
        List<OHubSource> current = OHubSettings.getInstance().getSources();
        return !current.equals(model.getSources());
    }

    @Override
    public void apply() throws ConfigurationException {
        List<OHubSource> sources = model.getSources();
        for (OHubSource source : sources) {
            if (StringUtils.isBlank(source.name())) {
                throw new ConfigurationException("Source name must not be empty.");
            }
            String error = OHubSource.validateLocation(source.location());
            if (error != null) {
                throw new ConfigurationException(source.name() + ": " + error);
            }
        }
        OHubSettings.getInstance().setSources(sources);
    }

    @Override
    public void reset() {
        model.setSources(OHubSettings.getInstance().getSources());
    }

    @Override
    public void disposeUIResources() {
        panel = null;
        table = null;
    }
}
