package com.tawkit.a.service;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import com.tawkit.a.provider.PrayerTimesProvider;
import com.tawkit.core.EventType;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Construit la liste des événements d'une journée, avec leur instant exact. */
public final class DaySchedule {

    private DaySchedule() { }

    /**
     * @param beforeMinutes minutes avant chaque prière pour BEFORE_PRAYER (0 = désactivé)
     * @return les événements du jour {@code date}, triés par heure. MIDNIGHT et LAST_THIRD
     *         peuvent tomber le lendemain (minuit islamique après minuit civil).
     */
    public static List<ScheduledEvent> build(LocalDate date, PrayerTimesProvider provider,
                                             int beforeMinutes, ZoneId zone) {
        List<ScheduledEvent> events = new ArrayList<>();
        DayTimes day = provider.timesFor(date);

        events.add(new ScheduledEvent(EventType.DAY_CHANGED, null, 0, date.atStartOfDay(zone)));

        for (Prayer p : Prayer.dailyPrayers()) {
            if (!p.hasAdhan()) {
                continue;                       // Shuruq : ni adhan ni alerte
            }
            ZonedDateTime time = instant(date, day, p, zone);
            events.add(new ScheduledEvent(EventType.PRAYER_TIME, p, 0, time));
            if (beforeMinutes > 0) {
                events.add(new ScheduledEvent(EventType.BEFORE_PRAYER, p, beforeMinutes,
                        time.minusMinutes(beforeMinutes)));
            }
        }

        // La nuit islamique : de Maghrib à Fajr du lendemain
        ZonedDateTime maghrib = instant(date, day, Prayer.MAGHRIB, zone);
        LocalDate next = date.plusDays(1);
        ZonedDateTime fajr = instant(next, provider.timesFor(next), Prayer.FAJR, zone);
        Duration night = Duration.between(maghrib, fajr);

        events.add(new ScheduledEvent(EventType.MIDNIGHT, null, 0,
                maghrib.plus(night.dividedBy(2))));
        events.add(new ScheduledEvent(EventType.LAST_THIRD, null, 0,
                maghrib.plus(night.multipliedBy(2).dividedBy(3))));

        events.sort(Comparator.comparing(ScheduledEvent::time));
        return events;
    }

    private static ZonedDateTime instant(LocalDate date, DayTimes day, Prayer p, ZoneId zone) {
        LocalTime t = day.get(p);
        if (t == null) {
            throw new IllegalStateException("Horaire manquant pour " + p + " le " + date);
        }
        return ZonedDateTime.of(date, t, zone);
    }
}