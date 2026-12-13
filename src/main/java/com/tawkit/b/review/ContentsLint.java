package com.tawkit.b.review;

import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Contrôles automatiques de saisie sur les contenus. Ils repèrent les fautes de frappe courantes
 * (espaces, lettres latines, caractères invisibles, sources manquantes...). Ils ne remplacent
 * JAMAIS la relecture du texte religieux par une personne compétente.
 */
public final class ContentsLint {

    public enum Level { ERREUR, AVERTISSEMENT }

    /** Un problème repéré : numéro du contenu (à partir de 1), identifiant, gravité, message. */
    public record Finding(int number, String id, Level level, String message) {
        @Override
        public String toString() {
            return level + " : contenu n°" + number + " : " + message;
        }
    }

    private ContentsLint() {
        // classe utilitaire
    }

    public static List<Finding> check(List<ContentItem> items) {
        List<Finding> findings = new ArrayList<>();
        Map<String, Integer> firstSeen = new HashMap<>();
        int number = 0;
        for (ContentItem item : items) {
            number++;
            checkText(findings, number, item);
            checkSource(findings, number, item);

            String key = item.getText().strip().replaceAll("\\s+", " ");
            Integer previous = firstSeen.putIfAbsent(key, number);
            if (previous != null && !key.isEmpty()) {
                add(findings, number, item, Level.AVERTISSEMENT, "même texte que le contenu n°" + previous);
            }
        }
        return findings;
    }

    public static long count(List<Finding> findings, Level level) {
        return findings.stream().filter(f -> f.level() == level).count();
    }

    private static void checkText(List<Finding> findings, int number, ContentItem item) {
        String text = item.getText();
        boolean announcement = item.getType() == ContentType.ANNOUNCEMENT;

        if (text.isBlank()) {
            add(findings, number, item, Level.ERREUR, "le texte est vide");
            return;
        }
        if (!text.equals(text.strip()) || text.contains("  ")) {
            add(findings, number, item, Level.AVERTISSEMENT, "espaces en trop (au début, à la fin ou doublés)");
        }
        if (!announcement) {
            boolean arabic = text.codePoints().anyMatch(ContentsLint::isArabicLetter);
            if (!arabic) {
                add(findings, number, item, Level.ERREUR, "aucune lettre arabe dans le texte");
            } else if (text.codePoints().noneMatch(ContentsLint::isArabicDiacritic)) {
                add(findings, number, item, Level.AVERTISSEMENT,
                        "aucun signe diacritique (tashkil) : à faire vérifier");
            }
            if (text.codePoints().anyMatch(ContentsLint::isLatinLetter)) {
                add(findings, number, item, Level.AVERTISSEMENT, "lettres latines mélangées au texte arabe");
            }
        }
        if (text.codePoints().anyMatch(ContentsLint::isInvisible)) {
            add(findings, number, item, Level.AVERTISSEMENT,
                    "caractère invisible ou de contrôle (souvent après un copier-coller)");
        }
        if (text.codePoints().anyMatch(ContentsLint::isPresentationForm)) {
            add(findings, number, item, Level.AVERTISSEMENT,
                    "formes de présentation arabes (souvent copiées depuis un PDF) : à retaper ou à normaliser");
        }
        if (text.indexOf('\u0640') >= 0) {
            add(findings, number, item, Level.AVERTISSEMENT, "tatwil (ـ) inhabituel dans le texte");
        }
    }

    private static void checkSource(List<Finding> findings, int number, ContentItem item) {
        String source = item.getSource();
        boolean missing = source == null || source.isBlank();
        if (missing && item.getType() == ContentType.HADITH) {
            add(findings, number, item, Level.ERREUR, "source du hadith obligatoire (livre, numéro)");
        }
        if (missing && item.getType() == ContentType.AYAH) {
            add(findings, number, item, Level.AVERTISSEMENT, "sourate et verset manquants");
        }
        if (!missing && source.toUpperCase(Locale.ROOT).contains("PROVISOIRE")) {
            add(findings, number, item, Level.AVERTISSEMENT,
                    "texte provisoire : à remplacer par un texte validé");
        }
    }

    private static void add(List<Finding> findings, int number, ContentItem item, Level level, String message) {
        findings.add(new Finding(number, item.getId(), level, message));
    }

    private static boolean isArabicLetter(int cp) {
        return Character.isLetter(cp) && Character.UnicodeScript.of(cp) == Character.UnicodeScript.ARABIC;
    }

    private static boolean isLatinLetter(int cp) {
        return Character.isLetter(cp) && Character.UnicodeScript.of(cp) == Character.UnicodeScript.LATIN;
    }

    private static boolean isArabicDiacritic(int cp) {
        return (cp >= 0x064B && cp <= 0x065F) || cp == 0x0670;
    }

    private static boolean isInvisible(int cp) {
        return cp == 0x200B || cp == 0x200E || cp == 0x200F || cp == 0x061C || cp == 0x00AD
                || (cp >= 0x202A && cp <= 0x202E) || (cp >= 0x2066 && cp <= 0x2069) || cp == 0xFEFF;
    }

    /** Formes de présentation, sauf les signes d'usage courant : ﷺ ﷻ ﷽ et les parenthèses ornées ﴾ ﴿. */
    private static boolean isPresentationForm(int cp) {
        if (cp == 0xFDFA || cp == 0xFDFB || cp == 0xFDFD || cp == 0xFD3E || cp == 0xFD3F || cp == 0xFEFF) {
            return false;
        }
        return (cp >= 0xFB50 && cp <= 0xFDFF) || (cp >= 0xFE70 && cp <= 0xFEFE);
    }
}