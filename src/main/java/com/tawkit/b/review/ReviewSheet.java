package com.tawkit.b.review;

import com.tawkit.b.model.ContentItem;

import java.time.LocalDate;
import java.util.List;

/** Fiche de relecture : une page HTML (UTF-8, arabe de droite à gauche) à imprimer ou à envoyer au relecteur. */
public final class ReviewSheet {

    private ReviewSheet() {
        // classe utilitaire
    }

    public static String toHtml(List<ContentItem> items, List<ContentsLint.Finding> findings, LocalDate date) {
        StringBuilder html = new StringBuilder(8192);
        html.append("<!DOCTYPE html>\n<html lang=\"fr\">\n<head>\n<meta charset=\"UTF-8\">\n")
                .append("<title>Fiche de relecture des contenus</title>\n<style>\n")
                .append("body { font-family: Arial, sans-serif; margin: 24px; }\n")
                .append("table { border-collapse: collapse; width: 100%; }\n")
                .append("th, td { border: 1px solid #888; padding: 6px; vertical-align: top; }\n")
                .append("th { background: #eee; }\n")
                .append("td.ar { direction: rtl; text-align: right; font-size: 22px; line-height: 2;")
                .append(" font-family: Amiri, 'Traditional Arabic', 'Arial', serif; }\n")
                .append("td.note { width: 18%; }\n")
                .append("tr { page-break-inside: avoid; }\n")
                .append("</style>\n</head>\n<body>\n");

        html.append("<h1>Fiche de relecture des contenus</h1>\n")
                .append("<p>Établie le ").append(date).append(" : ").append(items.size()).append(" contenus.</p>\n")
                .append("<p>Relu par : ………………………………… Date : …………………… Signature : ……………………</p>\n");

        if (!findings.isEmpty()) {
            html.append("<h2>Points signalés automatiquement</h2>\n<ul>\n");
            for (ContentsLint.Finding finding : findings) {
                html.append("<li>").append(escape(finding.toString())).append("</li>\n");
            }
            html.append("</ul>\n");
        }

        html.append("<table>\n<tr><th>N°</th><th>Type</th><th>Contexte</th><th>Texte arabe</th>")
                .append("<th>Source</th><th>Répét.</th><th>Actif</th><th>Remarques</th></tr>\n");
        int number = 0;
        for (ContentItem item : items) {
            number++;
            html.append("<tr><td>").append(number).append("</td>")
                    .append("<td>").append(item.getType()).append("</td>")
                    .append("<td>").append(item.getContext()).append("</td>")
                    .append("<td class=\"ar\" lang=\"ar\" dir=\"rtl\">").append(escape(item.getText())).append("</td>")
                    .append("<td>").append(escape(item.getSource() == null ? "" : item.getSource())).append("</td>")
                    .append("<td>").append(item.getRepetitions() == null ? "" : item.getRepetitions()).append("</td>")
                    .append("<td>").append(item.isActive() ? "oui" : "non").append("</td>")
                    .append("<td class=\"note\"></td></tr>\n");
        }
        html.append("</table>\n</body>\n</html>\n");
        return html.toString();
    }

    /** Protège les caractères spéciaux du HTML et garde les retours à la ligne. */
    static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("\n", "<br>");
    }
}