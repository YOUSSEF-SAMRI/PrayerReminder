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

    /** Durée d'affichage du message d'iqama, en secondes. */
    public static final String KEY_IQAMA_MESSAGE_SEC = "a.iqama.message.sec";
    public static final int DEFAULT_IQAMA_MESSAGE_SEC = 30;

    /** Texte personnalisé du message d'iqama (vide = texte traduit par défaut). */
    public static final String KEY_IQAMA_MESSAGE = "a.iqama.message";

    /** Durée de l'écran noir après le message, en minutes. */
    public static final String KEY_BLACKOUT_MINUTES = "a.blackout.minutes";
    public static final int DEFAULT_BLACKOUT_MINUTES = 10;

    private AConfig() { }

    /** Minutes d'alerte avant chaque prière : 0 = désactivé, valeur invalide = 10. */
    public static int beforeMinutes(Function<String, String> reader) {
        return readInt(reader, KEY_BEFORE_MINUTES, DEFAULT_BEFORE_MINUTES, 0, MAX_BEFORE_MINUTES);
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

    /** Durée du message d'iqama : 30 s par défaut, entre 5 et 300. */
    public static int iqamaMessageSeconds(Function<String, String> reader) {
        return readInt(reader, KEY_IQAMA_MESSAGE_SEC, DEFAULT_IQAMA_MESSAGE_SEC, 5, 300);
    }

    /** Durée de l'écran noir : 10 min par défaut, entre 0 (désactivé) et 60. */
    public static int blackoutMinutes(Function<String, String> reader) {
        return readInt(reader, KEY_BLACKOUT_MINUTES, DEFAULT_BLACKOUT_MINUTES, 0, 60);
    }

    /** Durée du message d'iqama + de l'écran noir, en secondes : sert à placer PRAYER_END. */
    public static int afterIqamaSeconds(Function<String, String> reader) {
        return iqamaMessageSeconds(reader) + blackoutMinutes(reader) * 60;
    }

    private static int readInt(Function<String, String> reader, String key,
                               int fallback, int min, int max) {
        try {
            int v = Integer.parseInt(reader.apply(key).trim());
            return Math.max(min, Math.min(v, max));
        } catch (RuntimeException e) {                  // null, vide, "abc"
            return fallback;
        }
    }
}