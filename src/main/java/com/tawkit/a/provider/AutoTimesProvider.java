package com.tawkit.a.provider;

import com.tawkit.a.config.AConfig;
import com.tawkit.a.config.TimeValidator;
import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Horaires calculés d'après le lieu (a.lat, a.lon) et la méthode (a.method).
 * Les réglages sont relus à chaque appel : un changement dans l'admin s'applique tout de suite.
 * Le résultat est gardé en mémoire (le planificateur appelle plusieurs fois par seconde).
 */
public final class AutoTimesProvider implements PrayerTimesProvider {

    private static final int CACHE_SIZE = 8;

    private final AstroCalculator calculator;
    private final Function<String, String> config;
    private final ZoneId zone;

    private final Map<String, DayTimes> cache = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, DayTimes> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    public AutoTimesProvider(AstroCalculator calculator, Function<String, String> config,
                             ZoneId zone) {
        this.calculator = Objects.requireNonNull(calculator, "calculator");
        this.config = Objects.requireNonNull(config, "config");
        this.zone = Objects.requireNonNull(zone, "zone");
    }

    @Override
    public synchronized DayTimes timesFor(LocalDate date) {
        double lat = readNumber(AConfig.KEY_LAT, AConfig.DEFAULT_LAT, -90, 90);
        double lon = readNumber(AConfig.KEY_LON, AConfig.DEFAULT_LON, -180, 180);
        String method = readMethod();

        String key = date + "|" + lat + "|" + lon + "|" + method;
        DayTimes cached = cache.get(key);
        if (cached != null) {
            return cached;
        }

        Map<Prayer, LocalTime> times;
        try {
            times = calculator.compute(date, lat, lon, method, zone);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(e.getMessage());   // méthode inconnue
        }

        List<String> errors = TimeValidator.validate(asText(times));
        if (!errors.isEmpty()) {
            throw new IllegalStateException(
                    "Calcul automatique incohérent : " + String.join(" ; ", errors));
        }
        DayTimes day = new DayTimes(date, times);
        cache.put(key, day);
        return day;
    }

    private double readNumber(String key, double fallback, double min, double max) {
        String raw = config.apply(key);
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        double value;
        try {
            value = Double.parseDouble(raw.trim().replace(',', '.'));   // « 34,03 » à la française
        } catch (NumberFormatException e) {
            throw new IllegalStateException(key + " : valeur invalide \"" + raw + "\"");
        }
        if (!Double.isFinite(value) || value < min || value > max) {
            throw new IllegalStateException(
                    key + " : doit être entre " + min + " et " + max + " (reçu " + raw + ")");
        }
        return value;
    }

    private String readMethod() {
        String raw = config.apply(AConfig.KEY_METHOD);
        return (raw == null || raw.isBlank()) ? AConfig.DEFAULT_METHOD : raw.trim();
    }

    private static Map<Prayer, String> asText(Map<Prayer, LocalTime> times) {
        Map<Prayer, String> text = new EnumMap<>(Prayer.class);
        times.forEach((p, t) -> text.put(p, String.format("%02d:%02d", t.getHour(), t.getMinute())));
        return text;
    }
}