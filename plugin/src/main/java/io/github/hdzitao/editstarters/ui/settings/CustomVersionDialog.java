package io.github.hdzitao.editstarters.ui.settings;

import com.intellij.openapi.application.PathManager;
import com.intellij.openapi.fileChooser.FileChooser;
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.util.ui.FormBuilder;
import com.intellij.util.ui.JBUI;
import io.github.hdzitao.editstarters.ohub.OHubVersionEntry;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * 新增自定义版本弹窗。
 *
 * @version 5.0.0
 */
public class CustomVersionDialog extends DialogWrapper {
    private final JTextField nameField = new JTextField(30);
    private final JTextField rangeField = new JTextField(30);
    private final JRadioButton fileRadio = new JRadioButton("Local file", true);
    private final JRadioButton urlRadio = new JRadioButton("HTTP URL");
    private final JTextField fileField = new JTextField(30);
    private final JTextField urlField = new JTextField(30);

    private OHubVersionEntry entry;

    public CustomVersionDialog() {
        super(false);
        setTitle("Add Custom Version");
        init();
    }

    @Override
    protected @Nullable JComponent createCenterPanel() {
        fileField.setEditable(false);

        ButtonGroup group = new ButtonGroup();
        group.add(fileRadio);
        group.add(urlRadio);

        JPanel radios = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        radios.add(fileRadio);
        radios.add(urlRadio);

        JButton browse = new JButton("Choose...");
        browse.addActionListener(e -> chooseFile());

        JPanel fileRow = new JPanel(new BorderLayout(JBUI.scale(4), 0));
        fileRow.add(fileField, BorderLayout.CENTER);
        fileRow.add(browse, BorderLayout.EAST);

        JPanel urlRow = new JPanel(new BorderLayout());
        urlRow.add(urlField, BorderLayout.CENTER);

        JPanel sourceCards = new JPanel(new CardLayout());
        sourceCards.add(fileRow, "file");
        sourceCards.add(urlRow, "url");
        CardLayout cards = (CardLayout) sourceCards.getLayout();
        cards.show(sourceCards, "file");

        fileRadio.addActionListener(e -> showSource(sourceCards, "file"));
        urlRadio.addActionListener(e -> showSource(sourceCards, "url"));

        return FormBuilder.createFormBuilder()
                .addLabeledComponent("Name:", nameField)
                .addLabeledComponent("Version range:", rangeField)
                .addComponent(new JLabel("Range example: [3.5.0,3.6.0)"))
                .addLabeledComponent("Source:", radios)
                .addComponent(sourceCards)
                .getPanel();
    }

    private static void showSource(JPanel sourceCards, String card) {
        ((CardLayout) sourceCards.getLayout()).show(sourceCards, card);
        sourceCards.revalidate();
        sourceCards.repaint();
    }

    private void chooseFile() {
        VirtualFile file = FileChooser.chooseFile(
                FileChooserDescriptorFactory.createSingleFileDescriptor("json"), null, null);
        if (file != null) {
            fileField.setText(file.getPath());
        }
    }

    @Override
    protected void doOKAction() {
        String name = nameField.getText().trim();
        String range = rangeField.getText().trim();

        String inputError = OHubVersionEntry.validateNameAndRange(name, range);
        if (inputError != null) {
            setErrorText(inputError);
            return;
        }

        String target;
        if (fileRadio.isSelected()) {
            String file = fileField.getText().trim();
            if (file.isEmpty()) {
                setErrorText("Choose a metadata JSON file.");
                return;
            }
            try {
                target = copyIntoConfig(file);
            } catch (IOException e) {
                setErrorText("Failed to copy file: " + e.getMessage());
                return;
            }
        } else {
            target = urlField.getText().trim();
        }

        String error = OHubVersionEntry.validateUser(name, range, target);
        if (error != null) {
            setErrorText(error);
            return;
        }

        entry = new OHubVersionEntry(UUID.randomUUID().toString(), name, range, target, false, true);
        super.doOKAction();
    }

    private static String copyIntoConfig(String file) throws IOException {
        Path source = Paths.get(file);
        Path configDir = PathManager.getConfigDir();
        if (source.toAbsolutePath().normalize().startsWith(configDir.toAbsolutePath().normalize())) {
            return source.toString();
        }

        Path dir = configDir.resolve("editstarters/custom");
        Files.createDirectories(dir);
        Path target = dir.resolve(UUID.randomUUID() + ".json");
        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        return target.toString();
    }

    public @Nullable OHubVersionEntry getEntry() {
        return entry;
    }
}
