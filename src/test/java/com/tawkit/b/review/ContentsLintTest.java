package com.tawkit.b.review;

import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import com.tawkit.b.review.ContentsLint.Finding;
import com.tawkit.b.review.ContentsLint.Level;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.tawkit.b.model.ContentType.*;
import static org.junit.jupiter.api.Assertions.*;

class ContentsLintTest {

    private static final String BON = "بِسْمِ اللَّهِ";

    private static ContentItem item(ContentType type, String text, String source) {
        return new ContentItem(type, text, source, ContentContext.ANY, null);
    }

    private static boolean has(List<Finding> findings, Level level, String part) {
        return findings.stream().anyMatch(f -> f.level() == level && f.message().contains(part));
    }

    @Test
    void unTexteCorrectAvecSourceNeDonneAucunProbleme() {
        assertTrue(ContentsLint.check(List.of(item(AYAH, BON, "1:1"))).isEmpty());
    }

    @Test
    void unTexteVideEstUneErreur() {
        assertTrue(has(ContentsLint.check(List.of(item(AYAH, "   ", "1:1"))), Level.ERREUR, "vide"));
    }

    @Test
    void unTexteSansLettreArabeEstUneErreur() {
        assertTrue(has(ContentsLint.check(List.of(item(AYAH, "abc", "1:1"))), Level.ERREUR, "aucune lettre arabe"));
    }

    @Test
    void lesLettresLatinesDansUnTexteArabeSontSignalees() {
        assertTrue(has(ContentsLint.check(List.of(item(AYAH, BON + " ab", "1:1"))), Level.AVERTISSEMENT, "latines"));
    }

    @Test
    void uneAnnonceEnFrancaisEstAcceptee() {
        assertTrue(ContentsLint.check(List.of(item(ANNOUNCEMENT, "Réunion ce soir", null))).isEmpty());
    }

    @Test
    void lesEspacesEnTropSontSignales() {
        String texte = " " + BON.replace(" ", "  ") + " ";

        assertTrue(has(ContentsLint.check(List.of(item(AYAH, texte, "1:1"))), Level.AVERTISSEMENT, "espaces"));
    }

    @Test
    void lesCaracteresInvisiblesSontSignales() {
        assertTrue(has(ContentsLint.check(List.of(item(AYAH, "بِسْمِ\u200Fاللَّهِ", "1:1"))),
                Level.AVERTISSEMENT, "invisible"));
    }

    @Test
    void lesFormesDePresentationSontSignalees() {
        assertTrue(has(ContentsLint.check(List.of(item(AYAH, "بِسْمِ \uFEFB", "1:1"))),
                Level.AVERTISSEMENT, "présentation"));
    }

    @Test
    void lesSignesUsuelsNeSontPasSignales() {
        // ﷺ (U+FDFA) et les parenthèses ornées ﴾ ﴿ (U+FD3E, U+FD3F)
        assertTrue(ContentsLint.check(List.of(item(AYAH, "بِسْمِ \uFDFA \uFD3E \uFD3F", "1:1"))).isEmpty());
    }

    @Test
    void unTatwilEstSignale() {
        assertTrue(has(ContentsLint.check(List.of(item(AYAH, "بِسْـمِ", "1:1"))), Level.AVERTISSEMENT, "tatwil"));
    }

    @Test
    void unTexteSansSignesDiacritiquesEstSeulementUnAvertissement() {
        List<Finding> findings = ContentsLint.check(List.of(item(AYAH, "بسم الله", "1:1")));

        assertTrue(has(findings, Level.AVERTISSEMENT, "diacritique"));
        assertEquals(0, ContentsLint.count(findings, Level.ERREUR));
    }

    @Test
    void unHadithSansSourceEstUneErreur() {
        assertTrue(has(ContentsLint.check(List.of(item(HADITH, BON, null))), Level.ERREUR, "source du hadith"));
        assertEquals(0, ContentsLint.count(ContentsLint.check(List.of(item(HADITH, BON, "Bukhari 1"))), Level.ERREUR));
    }

    @Test
    void unVersetSansSourceEstUnAvertissement() {
        assertTrue(has(ContentsLint.check(List.of(item(AYAH, BON, null))), Level.AVERTISSEMENT, "sourate"));
    }

    @Test
    void uneSourceProvisoireEstSignalee() {
        assertTrue(has(ContentsLint.check(List.of(item(AYAH, BON, "PROVISOIRE : à remplacer"))),
                Level.AVERTISSEMENT, "provisoire"));
    }

    @Test
    void deuxContenusAvecLeMemeTexteSontSignalesSurLeSecond() {
        List<Finding> findings = ContentsLint.check(
                List.of(item(AYAH, BON, "1:1"), item(DUA, "بِسْمِ   اللَّهِ\n", null)));

        assertTrue(has(findings, Level.AVERTISSEMENT, "même texte que le contenu n°1"));
        assertTrue(findings.stream().anyMatch(f -> f.number() == 2));
    }

    @Test
    void onPeutCompterLesProblemesParGravite() {
        List<Finding> findings = List.of(
                new Finding(1, "a", Level.ERREUR, "x"),
                new Finding(2, "b", Level.AVERTISSEMENT, "y"),
                new Finding(3, "c", Level.AVERTISSEMENT, "z"));

        assertEquals(1, ContentsLint.count(findings, Level.ERREUR));
        assertEquals(2, ContentsLint.count(findings, Level.AVERTISSEMENT));
    }
}