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
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
    private final JPanel fileRow = new JPanel(new BorderLayout(JBUI.scale(4), 0));

    private OHubVersionEntry entry;

    public CustomVersionDialog() {
        super(false);
        setTitle("Add Custom Version");
        init();
    }

    @Override
    protected @Nullable JComponent createCenterPanel() {
        fileField.setEditable(false);
        urlField.setEnabled(false);

        ButtonGroup group = new ButtonGroup();
        group.add(fileRadio);
        group.add(urlRadio);
        fileRadio.addActionListener(e -> toggleSource());
        urlRadio.addActionListener(e -> toggleSource());

        JPanel radios = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        radios.add(fileRadio);
        radios.add(urlRadio);

        JButton browse = new JButton("Choose...");
        browse.addActionListener(e -> chooseFile());
        fileRow.add(fileField, BorderLayout.CENTER);
        fileRow.add(browse, BorderLayout.EAST);

        JPanel source = new JPanel();
        source.setLayout(new BoxLayout(source, BoxLayout.Y_AXIS));
        source.add(radios);
        source.add(fileRow);
        source.add(urlField);

        return FormBuilder.createFormBuilder()
                .addLabeledComponent("Name:", nameField)
                .addLabeledComponent("Version range:", rangeField)
                .addLabeledComponent("Source:", source)
                .addComponent(new JLabel("Range example: [3.5.0,3.6.0)"))
                .getPanel();
    }

    private void toggleSource() {
        boolean file = fileRadio.isSelected();
        fileRow.setVisible(file);
        urlField.setEnabled(!file);
        urlField.setVisible(!file);
        fileRow.getParent().revalidate();
        fileRow.getParent().repaint();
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
        Path source = Path.of(file);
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
