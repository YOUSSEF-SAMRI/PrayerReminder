package com.tawkit.a.provider;

import com.batoulapps.adhan.CalculationMethod;
import com.batoulapps.adhan.CalculationParameters;
import com.batoulapps.adhan.Coordinates;
import com.batoulapps.adhan.PrayerTimes;
import com.batoulapps.adhan.data.DateComponents;
import com.tawkit.a.model.Prayer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Calcul des horaires avec la bibliothèque adhan-java. */
public final class AdhanLibCalculator implements AstroCalculator {

    /** Méthodes acceptées dans a.method. */
    public static final List<String> METHODS = List.of(
            "MOROCCO", "MWL", "EGYPTIAN", "KARACHI", "UMM_AL_QURA", "NORTH_AMERICA");

    @Override
    public Map<Prayer, LocalTime> compute(LocalDate date, double latitude, double longitude,
                                          String method, ZoneId zone) {
        CalculationParameters params = parameters(method);
        PrayerTimes times = new PrayerTimes(
                new Coordinates(latitude, longitude),
                new DateComponents(date.getYear(), date.getMonthValue(), date.getDayOfMonth()),
                params);

        Map<Prayer, LocalTime> result = new EnumMap<>(Prayer.class);
        put(result, Prayer.FAJR, times.fajr, zone);
        put(result, Prayer.SHURUQ, times.sunrise, zone);
        put(result, Prayer.DHUHR, times.dhuhr, zone);
        put(result, Prayer.ASR, times.asr, zone);
        put(result, Prayer.MAGHRIB, times.maghrib, zone);
        put(result, Prayer.ISHA, times.isha, zone);
        return result;
    }

    private static CalculationParameters parameters(String method) {
        String name = method == null ? "" : method.trim().toUpperCase(Locale.ROOT);
        switch (name) {
            case "MOROCCO": {
                // Ministère des Habous : Fajr 19°, Isha 17°. Les ajustements de Dhuhr et de
                // Maghrib sont des valeurs de départ : à vérifier contre le calendrier officiel.
                CalculationParameters p = CalculationMethod.OTHER.getParameters();
                p.fajrAngle = 19.0;
                p.ishaAngle = 17.0;
                p.adjustments.dhuhr = 5;
                p.adjustments.maghrib = 5;
                return p;
            }
            case "MWL":
                return CalculationMethod.MUSLIM_WORLD_LEAGUE.getParameters();
            case "EGYPTIAN":
                return CalculationMethod.EGYPTIAN.getParameters();
            case "KARACHI":
                return CalculationMethod.KARACHI.getParameters();
            case "UMM_AL_QURA":
                return CalculationMethod.UMM_AL_QURA.getParameters();
            case "NORTH_AMERICA":
                return CalculationMethod.NORTH_AMERICA.getParameters();
            default:
                throw new IllegalArgumentException(
                        "Méthode de calcul inconnue : \"" + method + "\" (permises : " + METHODS + ")");
        }
    }

    private static void put(Map<Prayer, LocalTime> map, Prayer prayer, Date date, ZoneId zone) {
        if (date == null) {
            throw new IllegalStateException(
                    prayer + " : calcul impossible à cette latitude et à cette date");
        }
        map.put(prayer, date.toInstant().atZone(zone).toLocalTime().truncatedTo(ChronoUnit.MINUTES));
    }
}