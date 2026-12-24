package com.tawkit.b.review;

import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReviewSheetTest {

    private static final String BON = "بِسْمِ اللَّهِ";
    private static final LocalDate DATE = LocalDate.of(2026, 12, 13);

    private static ContentItem item(ContentType type, String text, String source) {
        return new ContentItem(type, text, source, ContentContext.ANY, null);
    }

    @Test
    void laFicheAfficheLeTexteArabeDeDroiteAGaucheEnUtf8() {
        String html = ReviewSheet.toHtml(List.of(item(ContentType.AYAH, BON, "1:1")), List.of(), DATE);

        assertTrue(html.contains("<meta charset=\"UTF-8\">"));
        assertTrue(html.contains("dir=\"rtl\""));
        assertTrue(html.contains(BON));
        assertTrue(html.contains("2026-12-13"));
    }

    @Test
    void sansProblemeLaFicheNAPasDeSectionDePointsSignales() {
        String html = ReviewSheet.toHtml(List.of(item(ContentType.AYAH, BON, "1:1")), List.of(), DATE);

        assertFalse(html.contains("Points signalés"));
    }

    @Test
    void lesPointsSignalesApparaissentEnHaut() {
        List<ContentItem> items = List.of(item(ContentType.HADITH, BON, null));

        String html = ReviewSheet.toHtml(items, ContentsLint.check(items), DATE);

        assertTrue(html.contains("Points signalés"));
        assertTrue(html.contains("contenu n°1"));
    }

    @Test
    void leHtmlEstProtegeContreLesCaracteresSpeciaux() {
        ContentItem piege = item(ContentType.DUA, "<script>alert(\"x\")</script> & fin\nligne 2", null);

        String html = ReviewSheet.toHtml(List.of(piege), List.of(), DATE);

        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&lt;script&gt;"));
        assertTrue(html.contains("&amp;"));
        assertTrue(html.contains("<br>"));
    }

    @Test
    void lesChampsAbsentsRestentVides() {
        String html = ReviewSheet.toHtml(List.of(item(ContentType.AYAH, BON, "1:1")), List.of(), DATE);

        assertTrue(html.contains("<td>1:1</td><td></td><td>oui</td>"));
    }

    @Test
    void laFichePeutEtreEcriteEtRelueEnUtf8(@TempDir Path dossier) throws IOException {
        Path fichier = dossier.resolve("fiche.html");
        String html = ReviewSheet.toHtml(List.of(item(ContentType.AYAH, BON, "1:1")), List.of(), DATE);

        Files.writeString(fichier, html, StandardCharsets.UTF_8);

        assertTrue(Files.readString(fichier, StandardCharsets.UTF_8).contains(BON));
    }
}