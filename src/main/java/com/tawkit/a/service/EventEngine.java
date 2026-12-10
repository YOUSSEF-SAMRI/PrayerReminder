package com.tawkit.a.service;

import com.tawkit.a.model.Prayer;
import com.tawkit.a.provider.PrayerTimesProvider;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;
import java.util.function.ToIntFunction;

/**
 * Dit, à chaque appel, quels événements doivent être publiés maintenant.
 * Aucune horloge, aucun thread, aucun bus : on lui donne {@code now}.
 *
 * <p>Règles :
 * <ul>
 *   <li>un événement n'est jamais publié deux fois, même si l'horloge recule ;</li>
 *   <li>un événement en retard de plus de {@link #GRACE} (veille, horloge réglée) est
 *       ignoré : on ne rejoue pas l'adhan de Dhuhr à 16h30.</li>
 * </ul>
 */
public final class EventEngine {

    /** Retard maximal toléré pour publier un événement. */
    static final Duration GRACE = Duration.ofSeconds(60);

    /** Durée de conservation des événements déjà vus. */
    private static final Duration KEEP = Duration.ofDays(3);

    private final PrayerTimesProvider provider;
    private final IntSupplier beforeMinutes;
    private final ToIntFunction<Prayer> iqamaDelay;
    private final Map<LocalDate, List<ScheduledEvent>> schedules = new HashMap<>();
    private final Map<String, ZonedDateTime> fired = new HashMap<>();

    /** Sans iqama (compatibilité avec A5). */
    public EventEngine(PrayerTimesProvider provider, IntSupplier beforeMinutes) {
        this(provider, beforeMinutes, p -> 0);
    }

    /**
     * @param beforeMinutes minutes d'alerte avant chaque prière (0 = désactivé)
     * @param iqamaDelay    délai adhan -> iqama par prière, en minutes (0 = pas d'iqama)
     */
    public EventEngine(PrayerTimesProvider provider, IntSupplier beforeMinutes,
                       ToIntFunction<Prayer> iqamaDelay) {
        this.provider = provider;
        this.beforeMinutes = beforeMinutes;
        this.iqamaDelay = iqamaDelay;
    }

    /** @return les événements à publier maintenant, triés par heure */
    public synchronized List<ScheduledEvent> poll(ZonedDateTime now) {
        LocalDate today = now.toLocalDate();
        List<ScheduledEvent> due = new ArrayList<>();

        // La veille aussi : son minuit islamique (ou l'iqama d'Isha) tombe après minuit civil.
        for (LocalDate d : List.of(today.minusDays(1), today)) {
            for (ScheduledEvent e : scheduleOf(d, now)) {
                if (e.time().isAfter(now)) {
                    continue;                                   // pas encore l'heure
                }
                if (fired.putIfAbsent(e.key(), e.time()) != null) {
                    continue;                                   // déjà vu
                }
                if (Duration.between(e.time(), now).compareTo(GRACE) <= 0) {
                    due.add(e);                                 // sinon : marqué, mais ignoré
                }
            }
        }

        cleanUp(today, now);
        due.sort(Comparator.comparing(ScheduledEvent::time));
        return due;
    }

    /** À appeler quand les horaires ou les délais changent (admin) : le planning est reconstruit. */
    public synchronized void invalidate() {
        schedules.clear();
    }

    private List<ScheduledEvent> scheduleOf(LocalDate date, ZonedDateTime now) {
        List<ScheduledEvent> cached = schedules.get(date);
        if (cached == null) {
            cached = DaySchedule.build(date, provider, beforeMinutes.getAsInt(),
                    iqamaDelay, now.getZone());
            schedules.put(date, cached);
        }
        return cached;
    }

    private void cleanUp(LocalDate today, ZonedDateTime now) {
        schedules.keySet().removeIf(d -> d.isBefore(today.minusDays(1)));
        fired.values().removeIf(t -> t.isBefore(now.minus(KEEP)));
    }
}