package com.tawkit.a.service;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.config.AConfig;
import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import com.tawkit.a.provider.PrayerTimesProvider;
import com.tawkit.core.AppClock;
import com.tawkit.core.EventType;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class IqamaScheduleTest {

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

    private PrayerTimesProvider provider(Map<Prayer, LocalTime> m) {
        return date -> new DayTimes(date, m);
    }

    private ZonedDateTime at(int h, int min, int s) {
        return ZonedDateTime.of(D, LocalTime.of(h, min, s), AppClock.ZONE);
    }

    private ScheduledEvent find(List<ScheduledEvent> events, EventType type, Prayer prayer) {
        return events.stream()
                .filter(e -> e.type() == type && e.prayer() == prayer)
                .findFirst().orElseThrow();
    }

    @Test
    void iqamaIsExactlyTheDelayAfterTheAdhan() {
        List<ScheduledEvent> events = DaySchedule.build(D, provider(times()), 10,
                AConfig::defaultIqama, AppClock.ZONE);

        for (Prayer p : new Prayer[] {Prayer.FAJR, Prayer.DHUHR, Prayer.ASR,
                Prayer.MAGHRIB, Prayer.ISHA}) {
            ScheduledEvent adhan = find(events, EventType.PRAYER_TIME, p);
            ScheduledEvent iqama = find(events, EventType.IQAMA, p);

            assertEquals(Duration.ofMinutes(AConfig.defaultIqama(p)),
                    Duration.between(adhan.time(), iqama.time()), p.name());
        }
    }

    @Test
    void zeroDelayMeansNoIqamaForThatPrayer() {
        List<ScheduledEvent> events = DaySchedule.build(D, provider(times()), 10,
                p -> p == Prayer.ASR ? 0 : 15, AppClock.ZONE);

        assertTrue(events.stream().noneMatch(
                e -> e.type() == EventType.IQAMA && e.prayer() == Prayer.ASR));
        assertTrue(events.stream().anyMatch(
                e -> e.type() == EventType.IQAMA && e.prayer() == Prayer.DHUHR));
    }

    @Test
    void shuruqNeverGetsAnIqama() {
        List<ScheduledEvent> events = DaySchedule.build(D, provider(times()), 10,
                p -> 15, AppClock.ZONE);

        assertTrue(events.stream().noneMatch(e -> e.prayer() == Prayer.SHURUQ));
    }

    @Test
    void iqamaAfterMidnightFallsOnTheNextDay() {
        Map<Prayer, LocalTime> m = times();
        m.put(Prayer.ISHA, LocalTime.of(23, 55));

        List<ScheduledEvent> events = DaySchedule.build(D, provider(m), 10,
                p -> 15, AppClock.ZONE);
        ScheduledEvent iqama = find(events, EventType.IQAMA, Prayer.ISHA);

        assertEquals(D.plusDays(1), iqama.time().toLocalDate());
        assertEquals(LocalTime.of(0, 10), iqama.time().toLocalTime());
    }

    @Test
    void engineReadsTheDelayFromTheConfigAtEachSchedule() {
        Map<String, String> config = new HashMap<>();
        config.put("a.iqama.DHUHR", "20");
        EventEngine engine = new EventEngine(provider(times()), () -> 0,
                p -> AConfig.iqamaDelay(p, k -> config.get(k)));
        engine.poll(at(12, 0, 0));

        engine.poll(at(13, 0, 0));                               // adhan

        assertTrue(engine.poll(at(13, 19, 59)).isEmpty());
        List<ScheduledEvent> due = engine.poll(at(13, 20, 0));
        assertEquals(1, due.size());
        assertEquals(EventType.IQAMA, due.get(0).type());
        assertEquals(Prayer.DHUHR, due.get(0).prayer());
        assertTrue(engine.poll(at(13, 20, 1)).isEmpty());        // une seule fois
    }

    @Test
    void iqamaOfIshaAfterMidnightIsPublishedOnceOnTheNextDay() {
        Map<Prayer, LocalTime> m = times();
        m.put(Prayer.ISHA, LocalTime.of(23, 55));
        EventEngine engine = new EventEngine(provider(m), () -> 0, p -> 15);
        engine.poll(at(23, 54, 0));

        ZonedDateTime next = ZonedDateTime.of(D.plusDays(1), LocalTime.of(0, 10, 0), AppClock.ZONE);

        assertEquals(EventType.IQAMA, engine.poll(next).stream()
                .filter(e -> e.type() == EventType.IQAMA).findFirst().orElseThrow().type());
        assertTrue(engine.poll(next.plusSeconds(1)).stream()
                .noneMatch(e -> e.type() == EventType.IQAMA));
    }

    @Test
    void aFullDayPublishesEachEventExactlyOnceWithIqama() {
        EventEngine engine = new EventEngine(provider(times()), () -> 10, AConfig::defaultIqama);
        Map<String, Integer> counts = new HashMap<>();
        ZonedDateTime end = at(0, 0, 0).plusDays(1).plusMinutes(30);

        for (ZonedDateTime t = at(0, 0, 0); !t.isAfter(end); t = t.plusSeconds(1)) {
            for (ScheduledEvent ev : engine.poll(t)) {
                counts.merge(ev.key(), 1, Integer::sum);
            }
        }

        assertTrue(counts.values().stream().allMatch(c -> c == 1));
        assertEquals(20, counts.size());     // les 15 de A5 + 5 iqamas
    }
}