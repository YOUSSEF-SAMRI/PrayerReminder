package com.tawkit.core;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

/**
 * Onglet « Sauvegarde » de la fenêtre admin (tâche C11) : export, import et réinitialisation
 * d'usine des réglages.
 *
 * <p>Contrairement aux autres onglets, ses boutons agissent <b>tout de suite</b> : il ne
 * renvoie aucune valeur à enregistrer. Après un import ou une réinitialisation, la fenêtre
 * admin se ferme : les autres onglets affichaient d'anciennes valeurs, et un clic sur
 * « Enregistrer » les aurait réécrites par-dessus les nouveaux réglages.
 *
 * <p>Les textes viennent de {@link I18n} (C10).
 */
public class BackupTab implements AdminTab {

    static final String DEFAULT_FILE_NAME = "tawkit-reglages.properties";

    private final SettingsTransfer transfer;
    private final I18n i18n;
    private final JLabel noteLabel = new JLabel();
    private final JLabel pathsLabel = new JLabel();
    private final JButton exportButton = new JButton();
    private final JButton importButton = new JButton();
    private final JButton resetButton = new JButton();
    private final JPanel panel;

    public BackupTab(SettingsTransfer transfer, I18n i18n) {
        this.transfer = transfer;
        this.i18n = i18n;
        this.panel = buildPanel();
        applyTexts();
    }

    @Override
    public String getTitle() {
        return i18n.t("backup.title");
    }

    @Override
    public JComponent getComponent() {
        return panel;
    }

    @Override
    public void load(ConfigService config) {
        applyTexts();                      // rien d'autre à afficher : pas de valeur
    }

    /** Aucune valeur à enregistrer : les boutons agissent immédiatement. */
    @Override
    public Map<String, String> getValues() {
        return Map.of();
    }

    /** Réécrit tous les libellés dans la langue active. */
    private void applyTexts() {
        noteLabel.setText(i18n.t("backup.note"));
        pathsLabel.setText(i18n.t("backup.paths"));
        exportButton.setText(i18n.t("backup.export"));
        importButton.setText(i18n.t("backup.import"));
        resetButton.setText(i18n.t("backup.reset"));
    }

    private JPanel buildPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 8, 8, 8);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;

        exportButton.addActionListener(e -> export());
        importButton.addActionListener(e -> importSettings());
        resetButton.addActionListener(e -> factoryReset());

        c.gridy = 0;
        p.add(noteLabel, c);
        c.gridy = 1;
        p.add(exportButton, c);
        c.gridy = 2;
        p.add(importButton, c);
        c.gridy = 3;
        p.add(resetButton, c);
        c.gridy = 4;
        p.add(pathsLabel, c);

        // Pousse tout vers le haut.
        c.gridy = 5; c.weighty = 1;
        p.add(new JLabel(), c);
        return p;
    }

    private FileNameExtensionFilter filter() {
        return new FileNameExtensionFilter(i18n.t("backup.fileFilter"), "properties");
    }

    private void export() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(DEFAULT_FILE_NAME));
        chooser.setFileFilter(filter());
        if (chooser.showSaveDialog(panel) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        if (!target.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".properties")) {
            target = target.resolveSibling(target.getFileName() + ".properties");
        }
        if (Files.exists(target) && !confirm(i18n.t("backup.confirmOverwrite"))) {
            return;
        }
        try {
            transfer.export(target);
            info(i18n.t("backup.exported", target));
        } catch (IOException e) {
            warn(i18n.t("backup.exportFail", e.getMessage()));
        }
    }

    private void importSettings() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(filter());
        if (chooser.showOpenDialog(panel) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        if (!confirm(i18n.t("backup.confirmImport"))) {
            return;
        }
        String error = transfer.importFrom(chooser.getSelectedFile().toPath());
        if (error != null) {
            warn(i18n.t("backup.importRefused", error));
            return;
        }
        info(i18n.t("backup.imported"));
        closeDialog();
    }

    private void factoryReset() {
        if (!confirm(i18n.t("backup.confirmReset"))) {
            return;
        }
        transfer.factoryReset();
        info(i18n.t("backup.resetDone"));
        closeDialog();
    }

    /** Ferme la fenêtre admin, sans enregistrer ce que les autres onglets affichent. */
    private void closeDialog() {
        Window window = SwingUtilities.getWindowAncestor(panel);
        if (window != null) {
            window.dispose();
        }
    }

    private boolean confirm(String text) {
        return JOptionPane.showConfirmDialog(SwingUtilities.getWindowAncestor(panel), text,
                i18n.t("backup.title"), JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                == JOptionPane.YES_OPTION;
    }

    private void info(String text) {
        JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(panel), text,
                i18n.t("backup.title"), JOptionPane.INFORMATION_MESSAGE);
    }

    private void warn(String text) {
        JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(panel), text,
                i18n.t("backup.title"), JOptionPane.WARNING_MESSAGE);
    }
}