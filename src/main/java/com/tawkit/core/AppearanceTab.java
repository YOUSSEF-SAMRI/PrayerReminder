package com.tawkit.core;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Onglet « Apparence » de la fenêtre admin (tâche C7) : image de fond d'écran et mode
 * plein écran sans bordures pour la TV.
 *
 * <p>Clés : {@code c.background.image} (champ vide = pas d'image : couleur du thème) et
 * {@code c.fullscreen}. L'enregistrement est refusé si l'image est absente, n'est pas jpg
 * ou png, dépasse 1 Mo ou est illisible. Les textes viennent de {@link I18n} (C10).
 */
public class AppearanceTab implements AdminTab {

    private final I18n i18n;
    private final JLabel imageLabel = new JLabel();
    private final JTextField image = new JTextField(32);
    private final JButton browseButton = new JButton();
    private final JButton removeButton = new JButton();
    private final JLabel folderLabel = new JLabel();
    private final JTextField folder = new JTextField(32);
    private final JButton folderBrowseButton = new JButton();
    private final JButton folderRemoveButton = new JButton();
    private final JCheckBox fullscreen = new JCheckBox();
    private final JPanel panel = buildPanel();

    public AppearanceTab(I18n i18n) {
        this.i18n = i18n;
        applyTexts();
    }

    @Override
    public String getTitle() {
        return i18n.t("appearance.title");
    }

    @Override
    public JComponent getComponent() {
        return panel;
    }

    @Override
    public void load(ConfigService config) {
        applyTexts();
        image.setText(config.get(BackgroundImage.KEY_IMAGE, ""));
        folder.setText(config.get(ThemeService.KEY_FOLDER, ""));
        fullscreen.setSelected(Boolean.parseBoolean(
                config.get(FullscreenService.KEY_FULLSCREEN, "false").trim()));
    }

    @Override
    public Map<String, String> getValues() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put(BackgroundImage.KEY_IMAGE, image.getText().trim());
        values.put(ThemeService.KEY_FOLDER, folder.getText().trim());
        values.put(FullscreenService.KEY_FULLSCREEN, String.valueOf(fullscreen.isSelected()));
        return values;
    }

    @Override
    public String validate() {
        String directory = folder.getText().trim();
        if (!directory.isEmpty() && !new java.io.File(directory).isDirectory()) {
            return i18n.t("appearance.folderError");
        }
        String path = image.getText().trim();
        if (path.isEmpty()) {
            return null;                          // pas d'image : autorisé
        }
        String error = BackgroundImage.check(path, i18n);
        return error == null ? null : i18n.t("appearance.imageError", error);
    }

    /** Réécrit tous les libellés dans la langue active. */
    private void applyTexts() {
        imageLabel.setText(i18n.t("appearance.image"));
        browseButton.setText(i18n.t("appearance.browse"));
        removeButton.setText(i18n.t("appearance.remove"));
        folderLabel.setText(i18n.t("appearance.folder"));
        folderBrowseButton.setText(i18n.t("appearance.browse"));
        folderRemoveButton.setText(i18n.t("appearance.remove"));
        fullscreen.setText(i18n.t("appearance.fullscreen"));
    }

    private JPanel buildPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.anchor = GridBagConstraints.WEST;

        browseButton.addActionListener(e -> browse());
        removeButton.addActionListener(e -> image.setText(""));

        c.gridy = 0;
        c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        p.add(imageLabel, c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        p.add(image, c);
        c.gridx = 2; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        p.add(browseButton, c);
        c.gridx = 3;
        p.add(removeButton, c);

        folderBrowseButton.addActionListener(e -> browseFolder());
        folderRemoveButton.addActionListener(e -> folder.setText(""));
        c.gridy = 1;
        c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        p.add(folderLabel, c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        p.add(folder, c);
        c.gridx = 2; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        p.add(folderBrowseButton, c);
        c.gridx = 3;
        p.add(folderRemoveButton, c);

        c.gridy = 2;
        c.gridx = 0; c.gridwidth = 4;
        p.add(fullscreen, c);
        c.gridwidth = 1;

        // Pousse tout vers le haut.
        c.gridx = 0; c.gridy = 3; c.weighty = 1;
        p.add(new JLabel(), c);
        return p;
    }

    private void browseFolder() {
        JFileChooser chooser = new JFileChooser(folder.getText().trim());
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(panel) == JFileChooser.APPROVE_OPTION) {
            folder.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void browse() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter(
                i18n.t("appearance.fileFilter"), "jpg", "jpeg", "png"));
        String current = image.getText().trim();
        if (!current.isEmpty()) {
            chooser.setSelectedFile(new java.io.File(current));
        }
        if (chooser.showOpenDialog(panel) == JFileChooser.APPROVE_OPTION) {
            image.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }
}