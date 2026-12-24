package com.tawkit.a.provider;

import com.tawkit.a.config.TimeValidator;
import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Corrige les horaires du fournisseur enveloppé : décalage en minutes ({@code a.adjust.<PRIÈRE>})
 * ou horaire imposé ({@code a.fixed.<PRIÈRE>}). Un horaire imposé l'emporte sur le décalage.
 * Les réglages sont relus à chaque appel.
 */
public final class AdjustedTimesProvider implements PrayerTimesProvider {

    public static final String ADJUST_PREFIX = "a.adjust.";
    public static final String FIXED_PREFIX = "a.fixed.";
    public static final int MAX_ADJUST_MINUTES = 30;

    private final PrayerTimesProvider delegate;
    private final Function<String, String> config;

    public AdjustedTimesProvider(PrayerTimesProvider delegate, Function<String, String> config) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public DayTimes timesFor(LocalDate date) {
        DayTimes base = delegate.timesFor(date);
        Map<Prayer, LocalTime> times = new EnumMap<>(Prayer.class);
        times.putAll(base.times());
        boolean changed = false;

        for (Prayer p : Prayer.dailyPrayers()) {
            LocalTime fixed = fixedTime(p);
            if (fixed != null) {
                times.put(p, fixed);
                changed = true;
                continue;
            }
            int minutes = adjustMinutes(p);
            LocalTime current = times.get(p);
            if (minutes != 0 && current != null) {
                times.put(p, current.plusMinutes(minutes));
                changed = true;
            }
        }

        if (changed) {                               // sinon : rien à re-vérifier
            List<String> errors = TimeValidator.validate(asText(times));
            if (!errors.isEmpty()) {
                throw new IllegalStateException("Après ajustements : " + String.join(" ; ", errors));
            }
        }
        return new DayTimes(date, times);
    }

    private LocalTime fixedTime(Prayer prayer) {
        String key = FIXED_PREFIX + prayer.name();
        String raw = config.apply(key);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return TimeValidator.parse(raw);
        } catch (DateTimeParseException e) {
            throw new IllegalStateException(key + " : format invalide \"" + raw + "\" (attendu HH:mm)");
        }
    }

    private int adjustMinutes(Prayer prayer) {
        String key = ADJUST_PREFIX + prayer.name();
        String raw = config.apply(key);
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        int minutes;
        try {
            minutes = Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException(key + " : valeur invalide \"" + raw + "\" (nombre de minutes attendu)");
        }
        if (Math.abs(minutes) > MAX_ADJUST_MINUTES) {
            throw new IllegalStateException(key + " : doit être entre -" + MAX_ADJUST_MINUTES
                    + " et +" + MAX_ADJUST_MINUTES + " (reçu " + minutes + ")");
        }
        return minutes;
    }

    private static Map<Prayer, String> asText(Map<Prayer, LocalTime> times) {
        Map<Prayer, String> text = new EnumMap<>(Prayer.class);
        times.forEach((p, t) -> text.put(p, String.format("%02d:%02d", t.getHour(), t.getMinute())));
        return text;
    }
}