package com.tawkit.a.service;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import com.tawkit.a.model.PrayerSlot;
import com.tawkit.core.AppClock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NextPrayerResolverTest {

    private Map<Prayer, LocalTime> times() {
        Map<Prayer, LocalTime> m = new EnumMap<>(Prayer.class);
        m.put(Prayer.FAJR, LocalTime.of(5, 30));
        m.put(Prayer.SHURUQ, LocalTime.of(7, 0));
        m.put(Prayer.DHUHR, LocalTime.of(13, 0));
        m.put(Prayer.ASR, LocalTime.of(16, 0));
        m.put(Prayer.MAGHRIB, LocalTime.of(18, 30));
        m.put(Prayer.ISHA, LocalTime.of(20, 0));
        return m;
    }

    private NextPrayerResolver resolver() {
        Map<Prayer, LocalTime> m = times();
        return new NextPrayerResolver(date -> new DayTimes(date, m));
    }

    private ZonedDateTime at(int month, int day, int hour, int minute, int second) {
        return ZonedDateTime.of(2026, month, day, hour, minute, second, 0, AppClock.ZONE);
    }

    @Test
    void beforeFajrTheNextIsFajrToday() {
        PrayerSlot slot = resolver().next(at(12, 8, 4, 0, 0));

        assertEquals(Prayer.FAJR, slot.prayer());
        assertEquals(LocalDate.of(2026, 12, 8), slot.time().toLocalDate());
        assertEquals(LocalTime.of(5, 30), slot.time().toLocalTime());
    }

    @Test
    void betweenTwoPrayersTheNextIsTheFollowingOne() {
        PrayerSlot slot = resolver().next(at(12, 8, 14, 0, 0));

        assertEquals(Prayer.ASR, slot.prayer());
        assertEquals(LocalDate.of(2026, 12, 8), slot.time().toLocalDate());
    }

    @Test
    void afterIshaTheNextIsFajrTomorrow() {
        PrayerSlot slot = resolver().next(at(12, 8, 21, 0, 0));

        assertEquals(Prayer.FAJR, slot.prayer());
        assertEquals(LocalDate.of(2026, 12, 9), slot.time().toLocalDate());
    }

    @Test
    void exactlyAtPrayerTimeThatPrayerIsConsideredPassed() {
        PrayerSlot slot = resolver().next(at(12, 8, 13, 0, 0));

        assertEquals(Prayer.ASR, slot.prayer());
    }

    @Test
    void oneSecondBeforePrayerTheNextIsThatPrayer() {
        PrayerSlot slot = resolver().next(at(12, 8, 12, 59, 59));

        assertEquals(Prayer.DHUHR, slot.prayer());
    }

    @Test
    void justAfterMidnightTheNextIsFajrToday() {
        PrayerSlot slot = resolver().next(at(12, 9, 0, 30, 0));

        assertEquals(Prayer.FAJR, slot.prayer());
        assertEquals(LocalDate.of(2026, 12, 9), slot.time().toLocalDate());
    }

    @Test
    void afterIshaOnDecember31TheNextFajrIsOnJanuary1() {
        PrayerSlot slot = resolver().next(at(12, 31, 21, 0, 0));

        assertEquals(Prayer.FAJR, slot.prayer());
        assertEquals(LocalDate.of(2027, 1, 1), slot.time().toLocalDate());
    }

    @Test
    void shuruqIsReturnedWhenItIsTheNextEvent() {
        PrayerSlot slot = resolver().next(at(12, 8, 6, 0, 0));

        assertEquals(Prayer.SHURUQ, slot.prayer());
    }

    @Test
    void missingTimeIsReportedClearly() {
        Map<Prayer, LocalTime> incomplete = times();
        incomplete.remove(Prayer.ASR);
        NextPrayerResolver r = new NextPrayerResolver(date -> new DayTimes(date, incomplete));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> r.next(at(12, 8, 14, 0, 0)));

        assertTrue(ex.getMessage().contains("ASR"));
    }
}