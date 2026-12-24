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

    /** Prière du vendredi : heure (HH:mm, vide = heure de Dhuhr), délai d'iqama, message. */
    public static final String KEY_JUMUA_TIME = "a.jumua.time";
    public static final String KEY_JUMUA_DELAY = "a.jumua.delay";
    public static final String KEY_JUMUA_MESSAGE = "a.jumua.message";
    public static final int DEFAULT_JUMUA_DELAY = 30;

    /** Mode des horaires : « manual » (saisis à la main) ou « auto » (calculés). */
    public static final String KEY_MODE = "a.mode";

    /** Lieu et méthode du calcul automatique (par défaut : Fès, méthode du Maroc). */
    public static final String KEY_LAT = "a.lat";
    public static final String KEY_LON = "a.lon";
    public static final String KEY_METHOD = "a.method";
    public static final double DEFAULT_LAT = 34.0331;
    public static final double DEFAULT_LON = -5.0003;
    public static final String DEFAULT_METHOD = "MOROCCO";

    /** Écran d'adhan : a.adhan.FAJR.bg, a.adhan.FAJR.fg, .image, .message */
    public static final String KEY_ADHAN_PREFIX = "a.adhan.";
    /** Durée de l'écran d'adhan en secondes ; 0 = durée du fichier audio. */
    public static final String KEY_ADHAN_SECONDS = "a.adhan.sec";
    public static final int DEFAULT_ADHAN_SECONDS = 180;
    private static final int MAX_ADHAN_SECONDS = 900;

    private AConfig() { }

    public static String adhanKey(Prayer prayer, String property) {
        return KEY_ADHAN_PREFIX + prayer.name() + "." + property;
    }

    /**
     * Durée de l'écran d'adhan : la valeur saisie si elle est positive, sinon la durée du
     * fichier audio, sinon 180 s.
     */
    public static int adhanSeconds(Function<String, String> reader, int audioSeconds) {
        int chosen = readInt(reader, KEY_ADHAN_SECONDS, 0, 0, MAX_ADHAN_SECONDS);
        if (chosen > 0) {
            return chosen;
        }
        return audioSeconds > 0 ? Math.min(audioSeconds, MAX_ADHAN_SECONDS) : DEFAULT_ADHAN_SECONDS;
    }

    /** @return vrai si les horaires sont calculés automatiquement ; tout autre valeur = manuel */
    public static boolean isAuto(Function<String, String> reader) {
        String mode = reader.apply(KEY_MODE);
        return mode != null && mode.trim().equalsIgnoreCase("auto");
    }

    /** Minutes d'alerte avant chaque prière : 0 = désactivé, valeur invalide = 10. */
    public static int beforeMinutes(Function<String, String> reader) {
        return readInt(reader, KEY_BEFORE_MINUTES, DEFAULT_BEFORE_MINUTES, 0, MAX_BEFORE_MINUTES);
    }

    /**
     * Délai entre l'adhan et l'iqama, en minutes.
     * 0 = pas d'iqama ; valeur absente, invalide ou négative = délai par défaut ;
     * plafonné à 120. Shuruq n'a pas d'iqama. La prière du vendredi (JUMUA) lit
     * {@code a.jumua.delay} (30 par défaut).
     */
    public static int iqamaDelay(Prayer prayer, Function<String, String> reader) {
        if (!prayer.hasAdhan()) {
            return 0;
        }
        String key = prayer == Prayer.JUMUA ? KEY_JUMUA_DELAY : KEY_IQAMA_PREFIX + prayer.name();
        int fallback = defaultIqama(prayer);
        try {
            int v = Integer.parseInt(reader.apply(key).trim());
            return v < 0 ? fallback : Math.min(v, MAX_IQAMA_MINUTES);
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    /** Valeurs par défaut : 15, 15, 15, 10, 15 (cahier des charges) et 30 pour le vendredi. */
    public static int defaultIqama(Prayer prayer) {
        if (prayer == Prayer.JUMUA) {
            return DEFAULT_JUMUA_DELAY;
        }
        return prayer == Prayer.MAGHRIB ? 10 : 15;
    }

    /** Message d'iqama personnalisé pour cette prière (null ou vide = texte par défaut). */
    public static String iqamaMessage(Prayer prayer, Function<String, String> reader) {
        if (prayer == Prayer.JUMUA) {
            String friday = reader.apply(KEY_JUMUA_MESSAGE);
            if (friday != null && !friday.isBlank()) {
                return friday;
            }
        }
        return reader.apply(KEY_IQAMA_MESSAGE);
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