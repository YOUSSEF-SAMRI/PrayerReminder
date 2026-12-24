package com.tawkit.b.adhkar;

import com.tawkit.a.model.Prayer;
import com.tawkit.b.model.ContentContext;
import com.tawkit.core.ConfigService;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Règles : quelles séries d'adhkar afficher après la fin d'une prière, et avec quels réglages. */
public final class AdhkarSchedule {

    public static final String MORNING_ENABLED_KEY = "b.adhkar.morning.enabled";
    public static final String EVENING_ENABLED_KEY = "b.adhkar.evening.enabled";

    private AdhkarSchedule() {
        // classe utilitaire
    }

    /**
     * Séries à afficher l'une après l'autre. D'abord les adhkar de la prière, puis ceux du
     * matin (après Fajr) ou du soir (après Asr) s'ils sont activés. Aucune série pour une
     * prière sans adhan (Shuruq). Prière inconnue : seulement les adhkar de la prière.
     */
    public static List<ContentContext> contextsAfter(Optional<Prayer> prayer,
                                                     boolean morningEnabled, boolean eveningEnabled) {
        List<ContentContext> contexts = new ArrayList<>();
        if (prayer.isPresent() && !prayer.get().hasAdhan()) {
            return contexts;
        }
        contexts.add(ContentContext.AFTER_PRAYER);
        if (prayer.isPresent()) {
            if (prayer.get() == Prayer.FAJR && morningEnabled) {
                contexts.add(ContentContext.MORNING);
            }
            if (prayer.get() == Prayer.ASR && eveningEnabled) {
                contexts.add(ContentContext.EVENING);
            }
        }
        return contexts;
    }

    /** Un réglage est actif sauf s'il est écrit explicitement « false ». */
    public static boolean isEnabled(ConfigService config, String key) {
        return !"false".equalsIgnoreCase(config.get(key, "true").trim());
    }

    /** Clé de configuration de la durée (en minutes) de chaque série. */
    public static String minutesKey(ContentContext context) {
        return switch (context) {
            case MORNING -> "b.adhkar.morning.minutes";
            case EVENING -> "b.adhkar.evening.minutes";
            default -> "b.adhkar.minutes";
        };
    }
}