package com.tawkit.b.admin;

import com.tawkit.b.model.ContentItem;
import com.tawkit.b.review.ContentsLint;
import com.tawkit.b.review.ReviewSheet;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** Boutons « Vérifier les textes » et « Fiche de relecture » de l'onglet Contenus (tâche B12). */
public class ContentsReviewBar extends JPanel {

    private static final String TITLE = "Contenus";

    private final Component parent;
    private final Supplier<List<ContentItem>> currentContents;

    public ContentsReviewBar(Component parent, Supplier<List<ContentItem>> currentContents) {
        super(new FlowLayout(FlowLayout.LEFT, 4, 0));
        this.parent = parent;
        this.currentContents = currentContents;

        JButton checkButton = new JButton("Vérifier les textes");
        JButton sheetButton = new JButton("Fiche de relecture…");
        checkButton.addActionListener(e -> showFindings());
        sheetButton.addActionListener(e -> saveSheet());
        add(checkButton);
        add(sheetButton);
    }

    private void showFindings() {
        List<ContentsLint.Finding> findings = ContentsLint.check(currentContents.get());
        if (findings.isEmpty()) {
            JOptionPane.showMessageDialog(parent,
                    "Aucun problème de saisie détecté.\nCela ne remplace pas la relecture par une personne compétente.",
                    TITLE, JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        StringBuilder report = new StringBuilder();
        report.append(ContentsLint.count(findings, ContentsLint.Level.ERREUR)).append(" erreur(s), ")
                .append(ContentsLint.count(findings, ContentsLint.Level.AVERTISSEMENT)).append(" avertissement(s)\n\n");
        for (ContentsLint.Finding finding : findings) {
            report.append(finding).append('\n');
        }
        JTextArea area = new JTextArea(report.toString(), 18, 70);
        area.setEditable(false);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(700, 360));
        JOptionPane.showMessageDialog(parent, scroll, TITLE + " : vérification des textes",
                JOptionPane.WARNING_MESSAGE);
    }

    private void saveSheet() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Enregistrer la fiche de relecture");
        chooser.setFileFilter(new FileNameExtensionFilter("Page web (*.html)", "html"));
        chooser.setSelectedFile(new File("fiche-relecture.html"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = withHtmlExtension(chooser.getSelectedFile().toPath());
        List<ContentItem> items = currentContents.get();
        try {
            Files.writeString(target,
                    ReviewSheet.toHtml(items, ContentsLint.check(items), LocalDate.now()), StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(parent,
                    "Fiche enregistrée :\n" + target + "\nOuvre-la dans un navigateur pour l'imprimer.",
                    TITLE, JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(parent, "L'enregistrement a échoué : " + e.getMessage(), TITLE,
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private static Path withHtmlExtension(Path path) {
        String name = path.getFileName().toString();
        return name.toLowerCase(Locale.ROOT).endsWith(".html") ? path : path.resolveSibling(name + ".html");
    }
}