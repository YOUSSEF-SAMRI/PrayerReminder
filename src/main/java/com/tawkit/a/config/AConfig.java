package com.tawkit.a.config;

import java.util.function.Function;

/** Lecture des réglages du module A. */
public final class AConfig {

    public static final String KEY_BEFORE_MINUTES = "a.before.minutes";
    public static final int DEFAULT_BEFORE_MINUTES = 10;
    private static final int MAX_BEFORE_MINUTES = 120;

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
}