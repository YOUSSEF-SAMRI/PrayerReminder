package com.tawkit.a.provider;

import com.tawkit.a.model.Prayer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Map;

/** Calcule les six horaires d'un jour pour un lieu donné. */
public interface AstroCalculator {

    /**
     * @param method nom de la méthode de calcul (MOROCCO, MWL, EGYPTIAN...)
     * @param zone   fuseau dans lequel on veut les heures locales
     * @return les heures locales de FAJR, SHURUQ, DHUHR, ASR, MAGHRIB et ISHA
     * @throws IllegalArgumentException si la méthode est inconnue
     * @throws IllegalStateException    si le calcul est impossible (latitude extrême)
     */
    Map<Prayer, LocalTime> compute(LocalDate date, double latitude, double longitude,
                                   String method, ZoneId zone);
}