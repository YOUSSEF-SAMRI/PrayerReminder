package com.tawkit.core;

import java.time.Clock;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * Horloge officielle de l'application : toujours l'heure légale du Maroc, quel que soit
 * le réglage du système.
 *
 * <p>Depuis le 20 septembre 2026 (décret n° 2.26.530), le Maroc est en permanence à GMT
 * (UTC+0), sans changement pendant le Ramadan. On fixe donc UTC. On n'utilise pas
 * {@code Africa/Casablanca} : les JDK dont la base de fuseaux date d'avant ce
 * décret (dont le 21.0.12) donneraient encore UTC+1, donc une heure fausse.
 *
 * <p>À revoir si le Maroc change à nouveau d'heure légale. Une fois le JDK mis à jour,
 * on pourra remettre {@code ZoneId.of("Africa/Casablanca")}.
 *
 * <p>Tous les modules (en-tête, planificateur d'adhan, etc.) doivent utiliser cette
 * horloge au lieu de {@link Clock#systemDefaultZone()}.
 */
public final class AppClock {

    /** Fuseau de l'application : heure légale du Maroc (UTC+0). */
    public static final ZoneId ZONE = ZoneOffset.UTC;

    private AppClock() {
        // classe utilitaire : on ne l'instancie pas
    }

    /** @return l'horloge réelle, réglée sur {@link #ZONE} */
    public static Clock system() {
        return Clock.system(ZONE);
    }
}