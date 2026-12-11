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

class PrayerEndScheduleTest {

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

    private List<ScheduledEvent> build(Map<Prayer, LocalTime> m,
                                       java.util.function.ToIntFunction<Prayer> delay,
                                       int afterIqamaSeconds) {
        PrayerTimesProvider provider = date -> new DayTimes(date, m);
        return DaySchedule.build(D, provider, 0, delay, afterIqamaSeconds, AppClock.ZONE);
    }

    private List<ScheduledEvent> ends(List<ScheduledEvent> events) {
        return events.stream().filter(e -> e.type() == EventType.PRAYER_END).toList();
    }

    @Test
    void prayerEndIsAfterIqamaPlusMessageAndBlackout() {
        // iqama 13:15, message 30 s + écran noir 10 min -> 13:25:30
        List<ScheduledEvent> ends = ends(build(times(), p -> 15, 30 + 600));

        ScheduledEvent dhuhr = ends.stream()
                .filter(e -> e.prayer() == Prayer.DHUHR).findFirst().orElseThrow();
        assertEquals(LocalTime.of(13, 25, 30), dhuhr.time().toLocalTime());
        assertEquals(5, ends.size());
    }

    @Test
    void noPrayerEndWhenTheDurationIsNegative() {
        assertTrue(ends(build(times(), p -> 15, -1)).isEmpty());
    }

    @Test
    void noPrayerEndForAPrayerWithoutIqama() {
        List<ScheduledEvent> ends = ends(build(times(), p -> p == Prayer.ASR ? 0 : 15, 630));

        assertTrue(ends.stream().noneMatch(e -> e.prayer() == Prayer.ASR));
        assertEquals(4, ends.size());
    }

    @Test
    void noBlackoutStillGivesPrayerEndAfterTheMessage() {
        List<ScheduledEvent> ends = ends(build(times(), p -> 15, 30));

        ScheduledEvent dhuhr = ends.stream()
                .filter(e -> e.prayer() == Prayer.DHUHR).findFirst().orElseThrow();
        assertEquals(LocalTime.of(13, 15, 30), dhuhr.time().toLocalTime());
    }

    @Test
    void prayerEndOfIshaFallsOnTheNextDayWhenAfterMidnight() {
        Map<Prayer, LocalTime> m = times();
        m.put(Prayer.ISHA, LocalTime.of(23, 55));

        ScheduledEvent isha = ends(build(m, p -> 15, 630)).stream()
                .filter(e -> e.prayer() == Prayer.ISHA).findFirst().orElseThrow();

        assertEquals(D.plusDays(1), isha.time().toLocalDate());
        assertEquals(LocalTime.of(0, 20, 30), isha.time().toLocalTime());
    }
}