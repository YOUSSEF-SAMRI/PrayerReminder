package com.tawkit.b.admin;

import com.tawkit.b.model.ContentItem;
import com.tawkit.core.I18n;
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

    private final I18n i18n;
    private final Component parent;
    private final Supplier<List<ContentItem>> currentContents;

    public ContentsReviewBar(I18n i18n, Component parent, Supplier<List<ContentItem>> currentContents) {
        super(new FlowLayout(FlowLayout.LEFT, 4, 0));
        this.i18n = i18n;
        this.parent = parent;
        this.currentContents = currentContents;

        JButton checkButton = new JButton("b.ui.check");
        JButton sheetButton = new JButton("b.ui.sheet");
        checkButton.addActionListener(e -> showFindings());
        sheetButton.addActionListener(e -> saveSheet());
        add(checkButton);
        add(sheetButton);
    }

    private void showFindings() {
        List<ContentsLint.Finding> findings = ContentsLint.check(currentContents.get());
        if (findings.isEmpty()) {
            JOptionPane.showMessageDialog(parent,
                    i18n.t("b.ui.noProblem"),
                    i18n.t("b.contents.title"), JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        StringBuilder report = new StringBuilder();
        report.append(i18n.t("b.ui.counts",
                ContentsLint.count(findings, ContentsLint.Level.ERREUR),
                ContentsLint.count(findings, ContentsLint.Level.AVERTISSEMENT)));
        for (ContentsLint.Finding finding : findings) {
            report.append(finding).append('\n');
        }
        JTextArea area = new JTextArea(report.toString(), 18, 70);
        area.setEditable(false);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(700, 360));
        JOptionPane.showMessageDialog(parent, scroll, i18n.t("b.ui.checkTitle"),
                JOptionPane.WARNING_MESSAGE);
    }

    private void saveSheet() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(i18n.t("b.ui.saveSheet"));
        chooser.setFileFilter(new FileNameExtensionFilter(i18n.t("b.ui.webPage"), "html"));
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
                    i18n.t("b.ui.sheetSaved", target),
                    i18n.t("b.contents.title"), JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(parent, i18n.t("b.ui.sheetFailed", e.getMessage()), i18n.t("b.contents.title"),
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private static Path withHtmlExtension(Path path) {
        String name = path.getFileName().toString();
        return name.toLowerCase(Locale.ROOT).endsWith(".html") ? path : path.resolveSibling(name + ".html");
    }
}