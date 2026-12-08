package com.tawkit.core;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Textes affichés dans l'en-tête (tâche C6) : nom de la mosquée, heure, date
 * grégorienne et date hijri.
 *
 * <p>C'est un {@code record} : une simple boîte de 4 valeurs, avec {@code equals} généré
 * automatiquement. Aucun code graphique ici, donc la classe est testable sans écran.
 *
 * <p>Clés de configuration lues : {@code c.mosque.name}, {@code c.lang},
 * {@code c.clock.offsetMin} (décalage d'horloge, en minutes) et {@code c.hijri.offset}
 * (correction de la date hijri, de -2 à +2 jours).
 */
public record HeaderInfo(String mosqueName, String time, String gregorianDate, String hijriDate) {

    /** Clé de config : correction de la date hijri en jours. */
    static final String KEY_HIJRI_OFFSET = "c.hijri.offset";

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    /**
     * Calcule ce qu'il faut afficher à l'instant donné par l'horloge.
     *
     * @param config réglages actuels, relus à chaque appel
     * @param clock  horloge (la vraie en production, une horloge figée dans les tests)
     */
    public static HeaderInfo compute(ConfigService config, Clock clock) {
        String name = config.get(GeneralTab.KEY_NAME, GeneralTab.DEFAULT_NAME);
        if (name.isBlank()) {
            name = GeneralTab.DEFAULT_NAME;
        }
        String lang = config.get(GeneralTab.KEY_LANG, GeneralTab.DEFAULT_LANG);
        int clockOffset = config.getInt(GeneralTab.KEY_OFFSET, GeneralTab.DEFAULT_OFFSET);
        int hijriOffset = config.getInt(KEY_HIJRI_OFFSET, 0);

        // Le décalage d'horloge de l'admin est appliqué avant tout le reste :
        // l'heure ET les dates en dépendent (à 23h58 avec +5 min, on est déjà demain).
        LocalDateTime now = LocalDateTime.now(clock).plusMinutes(clockOffset);

        String gregorian = now.toLocalDate().format(
                DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.forLanguageTag(lang)));
        String hijri = HijriCalendar.format(now.toLocalDate(), hijriOffset, lang);

        return new HeaderInfo(name, now.format(TIME), gregorian, hijri);
    }
}