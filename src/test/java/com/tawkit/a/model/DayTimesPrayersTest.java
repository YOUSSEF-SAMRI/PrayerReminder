package com.tawkit.a.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DayTimesPrayersTest {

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

    @Test
    void aNormalDayHasTheSixUsualPrayers() {
        DayTimes day = new DayTimes(LocalDate.of(2026, 12, 10), times());

        assertEquals(List.of(Prayer.FAJR, Prayer.SHURUQ, Prayer.DHUHR,
                Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA), day.prayers());
    }

    @Test
    void jumuaTakesThePlaceOfDhuhr() {
        Map<Prayer, LocalTime> m = times();
        m.put(Prayer.JUMUA, LocalTime.of(12, 30));
        DayTimes day = new DayTimes(LocalDate.of(2026, 12, 11), m);

        assertEquals(List.of(Prayer.FAJR, Prayer.SHURUQ, Prayer.JUMUA,
                Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA), day.prayers());
    }

    @Test
    void aMissingPrayerStaysInTheListSoTheCallerCanReportIt() {
        Map<Prayer, LocalTime> m = times();
        m.remove(Prayer.ASR);
        DayTimes day = new DayTimes(LocalDate.of(2026, 12, 10), m);

        assertTrue(day.prayers().contains(Prayer.ASR));
        assertNull(day.get(Prayer.ASR));
    }
}