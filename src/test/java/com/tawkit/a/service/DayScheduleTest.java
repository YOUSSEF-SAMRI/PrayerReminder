package com.tawkit.a.service;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import com.tawkit.a.provider.PrayerTimesProvider;
import com.tawkit.core.AppClock;
import com.tawkit.core.EventType;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DayScheduleTest {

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

    private List<ScheduledEvent> build(int before) {
        Map<Prayer, LocalTime> m = times();
        PrayerTimesProvider provider = date -> new DayTimes(date, m);
        return DaySchedule.build(D, provider, before, AppClock.ZONE);
    }

    private ScheduledEvent find(List<ScheduledEvent> events, EventType type, Prayer prayer) {
        return events.stream()
                .filter(e -> e.type() == type && e.prayer() == prayer)
                .findFirst().orElseThrow();
    }

    @Test
    void fivePrayerTimeEventsAndNoneForShuruq() {
        List<ScheduledEvent> events = build(10);

        long count = events.stream().filter(e -> e.type() == EventType.PRAYER_TIME).count();

        assertEquals(5, count);
        assertTrue(events.stream().noneMatch(e -> e.prayer() == Prayer.SHURUQ));
    }

    @Test
    void beforePrayerIsPlacedBeforeThePrayerWithTheMinutes() {
        ScheduledEvent e = find(build(10), EventType.BEFORE_PRAYER, Prayer.DHUHR);

        assertEquals(10, e.minutes());
        assertEquals(LocalTime.of(12, 50), e.time().toLocalTime());
    }

    @Test
    void zeroMinutesDisablesBeforePrayer() {
        assertTrue(build(0).stream().noneMatch(e -> e.type() == EventType.BEFORE_PRAYER));
    }

    @Test
    void dayChangedIsAtStartOfDay() {
        ScheduledEvent e = find(build(10), EventType.DAY_CHANGED, null);

        assertEquals(ZonedDateTime.of(D, LocalTime.MIDNIGHT, AppClock.ZONE), e.time());
    }

    @Test
    void islamicMidnightIsHalfwayBetweenMaghribAndNextFajr() {
        // nuit : 18:30 -> 06:00 (11h30) ; milieu = 00:15 le lendemain
        ScheduledEvent e = find(build(10), EventType.MIDNIGHT, null);

        assertEquals(D.plusDays(1), e.time().toLocalDate());
        assertEquals(LocalTime.of(0, 15), e.time().toLocalTime());
    }

    @Test
    void lastThirdStartsTwoThirdsIntoTheNight() {
        // 2/3 de 11h30 = 7h40 -> 18:30 + 7:40 = 02:10 le lendemain
        ScheduledEvent e = find(build(10), EventType.LAST_THIRD, null);

        assertEquals(D.plusDays(1), e.time().toLocalDate());
        assertEquals(LocalTime.of(2, 10), e.time().toLocalTime());
    }

    @Test
    void eventsAreSortedByTime() {
        List<ScheduledEvent> events = build(10);

        for (int i = 1; i < events.size(); i++) {
            assertFalse(events.get(i).time().isBefore(events.get(i - 1).time()));
        }
    }

    @Test
    void missingFajrTomorrowIsReportedClearly() {
        Map<Prayer, LocalTime> full = times();
        Map<Prayer, LocalTime> noFajr = times();
        noFajr.remove(Prayer.FAJR);
        PrayerTimesProvider provider = date ->
                new DayTimes(date, date.equals(D) ? full : noFajr);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> DaySchedule.build(D, provider, 10, AppClock.ZONE));

        assertTrue(ex.getMessage().contains("FAJR"));
    }
}