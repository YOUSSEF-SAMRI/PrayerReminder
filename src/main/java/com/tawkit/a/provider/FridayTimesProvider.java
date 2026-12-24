package com.tawkit.a.provider;

import com.tawkit.a.config.AConfig;
import com.tawkit.a.config.TimeValidator;
import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Le vendredi, ajoute la prière du vendredi (JUMUA) aux horaires du jour, à la place de
 * Dhuhr. Les autres jours, les horaires sont ceux du fournisseur enveloppé, inchangés.
 */
public final class FridayTimesProvider implements PrayerTimesProvider {

    private final PrayerTimesProvider delegate;
    private final Function<String, String> config;

    public FridayTimesProvider(PrayerTimesProvider delegate, Function<String, String> config) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public DayTimes timesFor(LocalDate date) {
        DayTimes base = delegate.timesFor(date);
        if (date.getDayOfWeek() != DayOfWeek.FRIDAY) {
            return base;
        }

        LocalTime jumua = jumuaTime(base);
        LocalTime shuruq = base.get(Prayer.SHURUQ);
        LocalTime asr = base.get(Prayer.ASR);
        if (shuruq != null && !jumua.isAfter(shuruq)) {
            throw new IllegalStateException(
                    "JUMUA (" + jumua + ") doit être après SHURUQ (" + shuruq + ")");
        }
        if (asr != null && !jumua.isBefore(asr)) {
            throw new IllegalStateException(
                    "JUMUA (" + jumua + ") doit être avant ASR (" + asr + ")");
        }

        Map<Prayer, LocalTime> times = new EnumMap<>(Prayer.class);
        times.putAll(base.times());
        times.put(Prayer.JUMUA, jumua);
        return new DayTimes(date, times);
    }

    private LocalTime jumuaTime(DayTimes base) {
        String raw = config.apply(AConfig.KEY_JUMUA_TIME);
        if (raw == null || raw.isBlank()) {
            LocalTime dhuhr = base.get(Prayer.DHUHR);
            if (dhuhr == null) {
                throw new IllegalStateException("JUMUA : horaire manquant (et DHUHR absent)");
            }
            return dhuhr;
        }
        try {
            return TimeValidator.parse(raw);
        } catch (DateTimeParseException e) {
            throw new IllegalStateException("JUMUA : format invalide \"" + raw + "\" (attendu HH:mm)");
        }
    }
}