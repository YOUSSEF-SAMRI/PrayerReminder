package com.tawkit.a.service;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import com.tawkit.core.AppClock;
import com.tawkit.core.Event;
import com.tawkit.core.EventBus;
import com.tawkit.core.EventType;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class PrayerEndPublicationTest {

    private static final LocalDate D = LocalDate.of(2026, 12, 8);

    private static class RecordingBus implements EventBus {
        final List<Event> published = new ArrayList<>();

        @Override
        public void publish(Event event) {
            published.add(event);
        }

        @Override
        public void subscribe(EventType type, Consumer<Event> handler) { }
    }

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

    private EventEngine engine() {
        Map<Prayer, LocalTime> m = times();
        return new EventEngine(date -> new DayTimes(date, m), () -> 0, p -> 15, () -> 630);
    }

    private ZonedDateTime at(int h, int min, int s) {
        return ZonedDateTime.of(D, LocalTime.of(h, min, s), AppClock.ZONE);
    }

    @Test
    void prayerEndIsPublishedOnceAtTheScheduledTime() {
        EventEngine e = engine();
        e.poll(at(12, 0, 0));

        List<ScheduledEvent> due = e.poll(at(13, 25, 30));

        assertEquals(1, due.size());
        assertEquals(EventType.PRAYER_END, due.get(0).type());
        assertEquals(Prayer.DHUHR, due.get(0).prayer());
        assertTrue(e.poll(at(13, 25, 31)).isEmpty());
    }

    @Test
    void markFiredBeforeTheScheduledTimeStopsTheScheduledPublication() {
        EventEngine e = engine();
        e.poll(at(13, 20, 0));
        String key = ScheduledEvent.keyOf(EventType.PRAYER_END, Prayer.DHUHR, at(13, 25, 30));

        assertTrue(e.markFired(key, at(13, 25, 30)));
        assertFalse(e.markFired(key, at(13, 25, 30)));          // deuxième fois : refusé

        assertTrue(e.poll(at(13, 25, 30)).stream()
                .noneMatch(ev -> ev.type() == EventType.PRAYER_END));
    }

    @Test
    void endBlackoutNowPublishesPrayerEndExactlyOnce() {
        RecordingBus bus = new RecordingBus();
        AtomicReference<ZonedDateTime> now = new AtomicReference<>(at(13, 20, 0));
        PrayerScheduler scheduler = new PrayerScheduler(engine(), bus, now::get);
        scheduler.tick();                                        // rattrapage : rien à publier

        scheduler.endBlackoutNow(Prayer.DHUHR, at(13, 25, 30));  // clic sur l'écran noir
        scheduler.endBlackoutNow(Prayer.DHUHR, at(13, 25, 30));  // double clic

        assertEquals(List.of(Event.ofPrayer(EventType.PRAYER_END, "DHUHR")), bus.published);

        now.set(at(13, 25, 30));                                 // l'heure prévue arrive
        scheduler.tick();

        assertEquals(1, bus.published.size());                   // pas de doublon
    }
}