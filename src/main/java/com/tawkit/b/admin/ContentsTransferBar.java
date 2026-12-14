package com.tawkit.b.admin;

import com.tawkit.b.model.ContentItem;
import com.tawkit.b.storage.ContentsTransfer;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.awt.FlowLayout;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Boutons « Exporter » et « Importer » de l'onglet Contenus. L'import ne touche que le brouillon. */
public class ContentsTransferBar extends JPanel {

    private static final String TITLE = "Contenus";

    private final Component parent;
    private final Supplier<List<ContentItem>> currentContents;
    private final Consumer<List<ContentItem>> onImported;

    /**
     * @param currentContents fournit les contenus à exporter (le brouillon de l'écran)
     * @param onImported      reçoit les contenus d'un fichier valide, après confirmation de l'admin
     */
    public ContentsTransferBar(Component parent, Supplier<List<ContentItem>> currentContents,
                               Consumer<List<ContentItem>> onImported) {
        super(new FlowLayout(FlowLayout.LEFT, 4, 0));
        this.parent = parent;
        this.currentContents = currentContents;
        this.onImported = onImported;

        JButton exportButton = new JButton("Exporter…");
        JButton importButton = new JButton("Importer…");
        exportButton.addActionListener(e -> exportToFile());
        importButton.addActionListener(e -> importFromFile());
        add(exportButton);
        add(importButton);
    }

    private void exportToFile() {
        JFileChooser chooser = newChooser("Exporter les contenus");
        chooser.setSelectedFile(new File("contents.json"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = withJsonExtension(chooser.getSelectedFile().toPath());
        if (Files.exists(target) && JOptionPane.showConfirmDialog(parent,
                "Le fichier existe déjà. Le remplacer ?", TITLE, JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            ContentsTransfer.export(target, currentContents.get());
            JOptionPane.showMessageDialog(parent, "Contenus exportés dans :\n" + target, TITLE,
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException | IllegalArgumentException e) {
            warn("L'export a échoué : " + e.getMessage());
        }
    }

    private void importFromFile() {
        JFileChooser chooser = newChooser("Importer des contenus");
        if (chooser.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        ContentsTransfer.ImportResult result = ContentsTransfer.read(chooser.getSelectedFile().toPath());
        if (!result.isOk()) {
            warn("Import refusé, rien n'a été modifié.\n" + result.error());
            return;
        }
        int answer = JOptionPane.showConfirmDialog(parent,
                "Remplacer les " + currentContents.get().size() + " contenus actuels par les "
                        + result.items().size() + " contenus du fichier ?\n"
                        + "Rien n'est appliqué avant de cliquer sur « Enregistrer ».",
                TITLE, JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            onImported.accept(result.items());
        }
    }

    private static JFileChooser newChooser(String title) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(title);
        chooser.setFileFilter(new FileNameExtensionFilter("Fichiers JSON (*.json)", "json"));
        return chooser;
    }

    private static Path withJsonExtension(Path path) {
        String name = path.getFileName().toString();
        return name.toLowerCase(Locale.ROOT).endsWith(".json") ? path : path.resolveSibling(name + ".json");
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(parent, message, TITLE, JOptionPane.WARNING_MESSAGE);
    }
}