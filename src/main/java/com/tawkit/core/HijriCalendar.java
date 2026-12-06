package com.tawkit.core;

import java.time.LocalDate;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;

/**
 * Date hijri (tâche C6), calendrier Umm al-Qura, avec correction réglable de -2 à +2 jours
 * car l'observation locale du croissant peut différer du calendrier officiel saoudien.
 *
 * <p>Classe utilitaire sans état : elle ne lit aucune configuration. L'appelant lui
 * donne la date et la correction (clé {@code c.hijri.offset}).
 */
public final class HijriCalendar {

    /** Correction maximale permise, en jours, dans les deux sens. */
    public static final int MAX_OFFSET = 2;

    private static final String[] MONTHS_LATIN = {
            "Mouharram", "Safar", "Rabi' al-awwal", "Rabi' ath-thani",
            "Joumada al-oula", "Joumada ath-thania", "Rajab", "Cha'ban",
            "Ramadan", "Chawwal", "Dhou al-qi'da", "Dhou al-hijja"
    };

    private static final String[] MONTHS_ARABIC = {
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
            "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
            "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    };

    private HijriCalendar() {
        // classe utilitaire : on ne l'instancie pas
    }

    /**
     * Convertit une date grégorienne en date hijri.
     *
     * @param gregorian  la date du jour
     * @param offsetDays correction en jours ; ramenée dans [-2, +2] si elle sort de cet intervalle
     */
    public static HijrahDate toHijri(LocalDate gregorian, int offsetDays) {
        int offset = Math.max(-MAX_OFFSET, Math.min(MAX_OFFSET, offsetDays));
        return HijrahDate.from(gregorian.plusDays(offset));
    }

    /**
     * Texte affichable, par exemple « 24 Joumada ath-thania 1448 H » ou « 24 جمادى الآخرة 1448 هـ ».
     *
     * @param lang {@code "ar"} pour l'arabe ; toute autre valeur donne les noms en lettres latines
     */
    public static String format(LocalDate gregorian, int offsetDays, String lang) {
        HijrahDate h = toHijri(gregorian, offsetDays);
        int day = h.get(ChronoField.DAY_OF_MONTH);
        int month = h.get(ChronoField.MONTH_OF_YEAR);
        int year = h.get(ChronoField.YEAR);

        if ("ar".equals(lang)) {
            return day + " " + MONTHS_ARABIC[month - 1] + " " + year + " هـ";
        }
        return day + " " + MONTHS_LATIN[month - 1] + " " + year + " H";
    }
}