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
 */
public class BackupTab implements AdminTab {

    static final String DEFAULT_FILE_NAME = "tawkit-reglages.properties";

    private final SettingsTransfer transfer;
    private final JPanel panel;

    public BackupTab(SettingsTransfer transfer) {
        this.transfer = transfer;
        this.panel = buildPanel();
    }

    @Override
    public String getTitle() {
        return "Sauvegarde";
    }

    @Override
    public JComponent getComponent() {
        return panel;
    }

    @Override
    public void load(ConfigService config) {
        // rien à afficher : l'onglet ne montre pas de valeur
    }

    /** Aucune valeur à enregistrer : les boutons agissent immédiatement. */
    @Override
    public Map<String, String> getValues() {
        return Map.of();
    }

    private JPanel buildPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 8, 8, 8);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;

        JButton export = new JButton("Exporter les réglages…");
        JButton importer = new JButton("Importer des réglages…");
        JButton reset = new JButton("Réinitialiser (réglages d'usine)…");
        export.addActionListener(e -> export());
        importer.addActionListener(e -> importSettings());
        reset.addActionListener(e -> factoryReset());

        c.gridy = 0;
        p.add(new JLabel("Le mot de passe admin n'est ni exporté, ni modifié par un import ou une réinitialisation."), c);
        c.gridy = 1;
        p.add(export, c);
        c.gridy = 2;
        p.add(importer, c);
        c.gridy = 3;
        p.add(reset, c);
        c.gridy = 4;
        p.add(new JLabel("Les chemins de sons et d'images sont propres à chaque machine : à vérifier après un import."), c);

        // Pousse tout vers le haut.
        c.gridy = 5; c.weighty = 1;
        p.add(new JLabel(), c);
        return p;
    }

    private void export() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(DEFAULT_FILE_NAME));
        chooser.setFileFilter(new FileNameExtensionFilter("Réglages Tawkit (.properties)", "properties"));
        if (chooser.showSaveDialog(panel) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        if (!target.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".properties")) {
            target = target.resolveSibling(target.getFileName() + ".properties");
        }
        if (Files.exists(target) && !confirm("Ce fichier existe déjà. Le remplacer ?")) {
            return;
        }
        try {
            transfer.export(target);
            info("Réglages exportés vers :\n" + target);
        } catch (IOException e) {
            warn("Export impossible : " + e.getMessage());
        }
    }

    private void importSettings() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Réglages Tawkit (.properties)", "properties"));
        if (chooser.showOpenDialog(panel) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        if (!confirm("Importer ce fichier remplace TOUS les réglages actuels.\n"
                + "Le mot de passe admin est conservé. Continuer ?")) {
            return;
        }
        String error = transfer.importFrom(chooser.getSelectedFile().toPath());
        if (error != null) {
            warn("Import refusé : " + error + "\nRien n'a été modifié.");
            return;
        }
        info("Réglages importés.\nLa fenêtre d'administration va se fermer : rouvrez-la pour voir les nouveaux réglages.");
        closeDialog();
    }

    private void factoryReset() {
        if (!confirm("Tous les réglages vont être effacés (nom, thème, sons, horaires...).\n"
                + "Le mot de passe admin est conservé. Continuer ?")) {
            return;
        }
        transfer.factoryReset();
        info("Réglages d'usine rétablis.\nLa fenêtre d'administration va se fermer.");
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
                "Sauvegarde", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                == JOptionPane.YES_OPTION;
    }

    private void info(String text) {
        JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(panel), text,
                "Sauvegarde", JOptionPane.INFORMATION_MESSAGE);
    }

    private void warn(String text) {
        JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(panel), text,
                "Sauvegarde", JOptionPane.WARNING_MESSAGE);
    }
}