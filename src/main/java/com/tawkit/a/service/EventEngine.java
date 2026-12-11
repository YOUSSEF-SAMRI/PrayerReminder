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
    private final IntSupplier afterIqamaSeconds;
    private final Map<LocalDate, List<ScheduledEvent>> schedules = new HashMap<>();
    private final Map<String, ZonedDateTime> fired = new HashMap<>();

    /** Sans iqama (compatibilité avec A5). */
    public EventEngine(PrayerTimesProvider provider, IntSupplier beforeMinutes) {
        this(provider, beforeMinutes, p -> 0);
    }

    /** Avec iqama, sans PRAYER_END (compatibilité avec A6). */
    public EventEngine(PrayerTimesProvider provider, IntSupplier beforeMinutes,
                       ToIntFunction<Prayer> iqamaDelay) {
        this(provider, beforeMinutes, iqamaDelay, () -> -1);
    }

    /**
     * @param afterIqamaSeconds durée du message + de l'écran noir (PRAYER_END tombe à
     *                          l'iqama + cette durée ; négatif = pas de PRAYER_END)
     */
    public EventEngine(PrayerTimesProvider provider, IntSupplier beforeMinutes,
                       ToIntFunction<Prayer> iqamaDelay, IntSupplier afterIqamaSeconds) {
        this.provider = provider;
        this.beforeMinutes = beforeMinutes;
        this.iqamaDelay = iqamaDelay;
        this.afterIqamaSeconds = afterIqamaSeconds;
    }

    /** @return les événements à publier maintenant, triés par heure */
    public synchronized List<ScheduledEvent> poll(ZonedDateTime now) {
        LocalDate today = now.toLocalDate();
        List<ScheduledEvent> due = new ArrayList<>();

        // La veille aussi : son minuit islamique tombe après minuit civil.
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

    /**
     * Marque un événement comme déjà publié (par exemple PRAYER_END après un clic sur
     * l'écran noir), pour qu'il ne sorte pas une deuxième fois à l'heure prévue.
     *
     * @return vrai si l'événement n'avait pas encore été publié : l'appelant peut le publier
     */
    public synchronized boolean markFired(String key, ZonedDateTime time) {
        return fired.putIfAbsent(key, time) == null;
    }

    /** À appeler quand les horaires ou les délais changent (admin). */
    public synchronized void invalidate() {
        schedules.clear();
    }

    private List<ScheduledEvent> scheduleOf(LocalDate date, ZonedDateTime now) {
        List<ScheduledEvent> cached = schedules.get(date);
        if (cached == null) {
            cached = DaySchedule.build(date, provider, beforeMinutes.getAsInt(),
                    iqamaDelay, afterIqamaSeconds.getAsInt(), now.getZone());
            schedules.put(date, cached);
        }
        return cached;
    }

    private void cleanUp(LocalDate today, ZonedDateTime now) {
        schedules.keySet().removeIf(d -> d.isBefore(today.minusDays(1)));
        fired.values().removeIf(t -> t.isBefore(now.minus(KEEP)));
    }
}