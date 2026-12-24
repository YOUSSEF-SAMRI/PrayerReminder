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

class PrayerSchedulerTest {

    private static final LocalDate D = LocalDate.of(2026, 12, 8);

    /** Faux bus : enregistre ce qu'on publie. */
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

    private ZonedDateTime at(int h, int min, int s) {
        return ZonedDateTime.of(D, LocalTime.of(h, min, s), AppClock.ZONE);
    }

    @Test
    void publishesTheDueEventsOnTheBus() {
        Map<Prayer, LocalTime> m = times();
        EventEngine engine = new EventEngine(date -> new DayTimes(date, m), () -> 10);
        RecordingBus bus = new RecordingBus();
        AtomicReference<ZonedDateTime> now = new AtomicReference<>(at(12, 0, 0));
        PrayerScheduler scheduler = new PrayerScheduler(engine, bus, now::get);

        scheduler.tick();                       // premier tour : rattrapage, rien à publier
        now.set(at(13, 0, 0));
        scheduler.tick();

        assertEquals(List.of(Event.ofPrayer(EventType.PRAYER_TIME, "DHUHR")), bus.published);
    }

    @Test
    void anErrorInTheEngineNeverEscapesTheLoop() {
        EventEngine broken = new EventEngine(date -> {
            throw new IllegalStateException("horaires invalides");
        }, () -> 10);
        PrayerScheduler scheduler =
                new PrayerScheduler(broken, new RecordingBus(), () -> at(12, 0, 0));

        assertDoesNotThrow(scheduler::tick);
        assertDoesNotThrow(scheduler::tick);
    }

    @Test
    void startAndStopCanBeCalledTwice() {
        Map<Prayer, LocalTime> m = times();
        EventEngine engine = new EventEngine(date -> new DayTimes(date, m), () -> 10);
        PrayerScheduler scheduler = new PrayerScheduler(engine, new RecordingBus(),
                () -> ZonedDateTime.now(AppClock.system()));

        assertDoesNotThrow(() -> {
            scheduler.start();
            scheduler.start();
            scheduler.stop();
            scheduler.stop();
        });
    }
}