package com.tawkit.a.service;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import com.tawkit.a.model.PrayerSlot;
import com.tawkit.a.provider.PrayerTimesProvider;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.Objects;

/**
 * Trouve la prochaine prière à partir d'un instant donné.
 * Fonction pure : elle ne lit jamais l'horloge, l'appelant lui donne {@code now}.
 */
public final class NextPrayerResolver {

    private final PrayerTimesProvider provider;

    public NextPrayerResolver(PrayerTimesProvider provider) {
        this.provider = Objects.requireNonNull(provider, "provider");
    }

    /**
     * @return la première prière strictement après {@code now} ; après Isha,
     *         c'est Fajr du lendemain. À l'instant exact d'une prière, celle-ci
     *         est considérée comme passée.
     */
    public PrayerSlot next(ZonedDateTime now) {
        LocalDate today = now.toLocalDate();
        DayTimes day = provider.timesFor(today);

        for (Prayer p : Prayer.dailyPrayers()) {
            ZonedDateTime instant = instantOf(today, day, p, now);
            if (instant.isAfter(now)) {
                return new PrayerSlot(p, instant);
            }
        }

        // Plus aucune prière aujourd'hui : Fajr de demain
        LocalDate tomorrow = today.plusDays(1);
        DayTimes tomorrowTimes = provider.timesFor(tomorrow);
        return new PrayerSlot(Prayer.FAJR, instantOf(tomorrow, tomorrowTimes, Prayer.FAJR, now));
    }

    private static ZonedDateTime instantOf(LocalDate date, DayTimes day, Prayer p, ZonedDateTime now) {
        LocalTime t = day.get(p);
        if (t == null) {
            throw new IllegalStateException("Horaire manquant pour " + p + " le " + date);
        }
        return ZonedDateTime.of(date, t, now.getZone());
    }
}