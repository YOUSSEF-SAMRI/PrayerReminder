package com.tawkit.a.service;

import java.time.Duration;

/** Met en forme un compte à rebours : HH:mm:ss. */
public final class CountdownFormatter {

    private CountdownFormatter() { }

    /**
     * Une durée négative donne 00:00:00. Les fractions de seconde sont arrondies
     * vers le haut : le compteur affiche 00:00:01 jusqu'au dernier instant, et
     * atteint 00:00:00 exactement à l'heure de la prière.
     */
    public static String format(Duration d) {
        if (d.isNegative()) {
            return "00:00:00";
        }
        Duration rounded = d.plusNanos(999_999_999);
        long hours = rounded.toHours();
        return String.format("%02d:%02d:%02d", hours,
                rounded.toMinutesPart(), rounded.toSecondsPart());
    }
}