package com.tawkit.a.config;

import com.tawkit.a.model.Prayer;
import java.util.function.Function;

/** Lecture des réglages du module A. */
public final class AConfig {

    public static final String KEY_BEFORE_MINUTES = "a.before.minutes";
    public static final int DEFAULT_BEFORE_MINUTES = 10;
    private static final int MAX_BEFORE_MINUTES = 120;

    /** Préfixe des délais d'iqama : a.iqama.FAJR, a.iqama.DHUHR... */
    public static final String KEY_IQAMA_PREFIX = "a.iqama.";
    private static final int MAX_IQAMA_MINUTES = 120;

    private AConfig() { }

    /** Minutes d'alerte avant chaque prière : 0 = désactivé, valeur invalide = 10. */
    public static int beforeMinutes(Function<String, String> reader) {
        try {
            int v = Integer.parseInt(reader.apply(KEY_BEFORE_MINUTES).trim());
            return Math.max(0, Math.min(v, MAX_BEFORE_MINUTES));
        } catch (RuntimeException e) {                  // null, vide, "abc"
            return DEFAULT_BEFORE_MINUTES;
        }
    }

    /**
     * Délai entre l'adhan et l'iqama, en minutes.
     * 0 = pas d'iqama ; valeur absente, invalide ou négative = délai par défaut ;
     * plafonné à 120. Shuruq n'a pas d'iqama ; le vendredi (JUMUA) a son propre
     * réglage (tâche A9) et renvoie 0 ici.
     */
    public static int iqamaDelay(Prayer prayer, Function<String, String> reader) {
        if (!prayer.hasAdhan() || prayer == Prayer.JUMUA) {
            return 0;
        }
        int fallback = defaultIqama(prayer);
        try {
            int v = Integer.parseInt(reader.apply(KEY_IQAMA_PREFIX + prayer.name()).trim());
            return v < 0 ? fallback : Math.min(v, MAX_IQAMA_MINUTES);
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    /** Valeurs du cahier des charges : 15, 15, 15, 10, 15. */
    public static int defaultIqama(Prayer prayer) {
        return prayer == Prayer.MAGHRIB ? 10 : 15;
    }
}