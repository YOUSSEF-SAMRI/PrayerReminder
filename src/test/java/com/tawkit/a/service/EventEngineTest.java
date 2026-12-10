package com.tawkit.a.service;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import com.tawkit.core.AppClock;
import com.tawkit.core.EventType;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntSupplier;
import org.junit.jupiter.api.Test;

class EventEngineTest {

    private static final LocalDate D = LocalDate.of(2026, 12, 8);

    private Map<Prayer, LocalTime> times() {
        Map<Prayer, LocalTime> m = new EnumMap<>(Prayer.class);
        m.put(Prayer.FAJR, LocalTime.of(6, 0));
        m.put(Prayer.SHURUQ, LocalTime.of(7, 30));
        m.put(Prayer.DHUHR, LocalTime.of(13, 0));
        m.put(Prayer.ASR, LocalTime.of(16, 0));
        m.put(Prayer.MAGHRIB, LocalTime.of(18, 30));
        m.put(Prayer.ISHA, LocalTime.of(20, 0));
        return m;
    }

    private EventEngine engine(IntSupplier before) {
        Map<Prayer, LocalTime> m = times();
        return new EventEngine(date -> new DayTimes(date, m), before);
    }

    private ZonedDateTime at(int h, int min, int s) {
        return ZonedDateTime.of(D, LocalTime.of(h, min, s), AppClock.ZONE);
    }

    @Test
    void nothingIsPublishedBeforeTheNextEvent() {
        EventEngine e = engine(() -> 10);
        e.poll(at(12, 0, 0));

        assertTrue(e.poll(at(12, 30, 0)).isEmpty());
    }

    @Test
    void beforePrayerIsPublishedWithItsMinutes() {
        EventEngine e = engine(() -> 10);
        e.poll(at(12, 0, 0));

        List<ScheduledEvent> due = e.poll(at(12, 50, 0));

        assertEquals(1, due.size());
        assertEquals(EventType.BEFORE_PRAYER, due.get(0).type());
        assertEquals(Prayer.DHUHR, due.get(0).prayer());
        assertEquals(10, due.get(0).minutes());
    }

    @Test
    void prayerTimeIsPublishedExactlyOnce() {
        EventEngine e = engine(() -> 10);
        e.poll(at(12, 0, 0));

        List<ScheduledEvent> first = e.poll(at(13, 0, 0));

        assertEquals(1, first.size());
        assertEquals(EventType.PRAYER_TIME, first.get(0).type());
        assertEquals(Prayer.DHUHR, first.get(0).prayer());
        assertTrue(e.poll(at(13, 0, 0)).isEmpty());   // même instant, deuxième appel
        assertTrue(e.poll(at(13, 0, 1)).isEmpty());   // une seconde plus tard
    }

    @Test
    void lateEventsAfterASleepAreSkippedAndNeverReplayed() {
        EventEngine e = engine(() -> 10);
        e.poll(at(12, 0, 0));

        // l'ordinateur se réveille à 16:30 : Dhuhr et Asr sont très en retard
        assertTrue(e.poll(at(16, 30, 0)).isEmpty());
        assertTrue(e.poll(at(16, 30, 1)).isEmpty());
    }

    @Test
    void goingBackwardsInTimeDoesNotPublishAgain() {
        EventEngine e = engine(() -> 10);
        e.poll(at(12, 0, 0));
        assertEquals(1, e.poll(at(13, 0, 0)).size());

        assertTrue(e.poll(at(12, 59, 0)).isEmpty());  // l'admin recule l'horloge
        assertTrue(e.poll(at(13, 0, 0)).isEmpty());   // la prière revient : pas de doublon
    }

    @Test
    void invalidateAppliesANewAlertDelay() {
        AtomicInteger before = new AtomicInteger(10);
        EventEngine e = engine(before::get);
        e.poll(at(12, 0, 0));

        before.set(20);
        e.invalidate();
        List<ScheduledEvent> due = e.poll(at(12, 40, 0));

        assertEquals(1, due.size());
        assertEquals(EventType.BEFORE_PRAYER, due.get(0).type());
        assertEquals(20, due.get(0).minutes());
    }

    @Test
    void aFullDayPublishesEachEventExactlyOnce() {
        EventEngine e = engine(() -> 10);
        Map<String, Integer> counts = new HashMap<>();
        ZonedDateTime end = at(0, 0, 0).plusDays(1).plusMinutes(30);

        // une seconde à la fois, du 8 à 00:00:00 au 9 à 00:30:00
        for (ZonedDateTime t = at(0, 0, 0); !t.isAfter(end); t = t.plusSeconds(1)) {
            for (ScheduledEvent ev : e.poll(t)) {
                assertNotEquals(Prayer.SHURUQ, ev.prayer());
                counts.merge(ev.key(), 1, Integer::sum);
            }
        }

        assertTrue(counts.values().stream().allMatch(c -> c == 1));
        // minuit et dernier tiers de la veille (2) + DAY_CHANGED du 8 (1) + 5 adhans
        // + 5 alertes + minuit du 8 au 9 (1) + DAY_CHANGED du 9 (1)
        assertEquals(15, counts.size());
    }
}