package com.tawkit.a.provider;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PrayerTimesFactoryTest {

    private static final LocalDate TUESDAY = LocalDate.of(2026, 12, 8);
    private static final LocalDate FRIDAY = LocalDate.of(2026, 12, 11);

    private final Map<String, String> config = new HashMap<>();

    private PrayerTimesProvider provider() {
        config.put("a.time.FAJR", "06:00");
        config.put("a.time.SHURUQ", "07:30");
        config.put("a.time.DHUHR", "13:00");
        config.put("a.time.ASR", "16:00");
        config.put("a.time.MAGHRIB", "18:30");
        config.put("a.time.ISHA", "20:00");
        return PrayerTimesFactory.create(config::get);
    }

    @Test
    void manualModeUsesTheTypedTimes() {
        assertEquals(LocalTime.of(13, 0), provider().timesFor(TUESDAY).get(Prayer.DHUHR));
    }

    @Test
    void autoModeUsesTheCalculatedTimes() {
        PrayerTimesProvider p = provider();
        config.put("a.mode", "auto");

        DayTimes day = p.timesFor(TUESDAY);

        assertTrue(day.get(Prayer.DHUHR).isAfter(LocalTime.of(11, 30)));
        assertTrue(day.get(Prayer.DHUHR).isBefore(LocalTime.of(13, 30)));
    }

    @Test
    void adjustmentsApplyOnTopOfTheMode() {
        PrayerTimesProvider p = provider();
        config.put("a.adjust.ASR", "2");

        assertEquals(LocalTime.of(16, 2), p.timesFor(TUESDAY).get(Prayer.ASR));
    }

    @Test
    void fridayHasJumuaAndOtherDaysDoNot() {
        PrayerTimesProvider p = provider();

        assertTrue(p.timesFor(FRIDAY).has(Prayer.JUMUA));
        assertFalse(p.timesFor(TUESDAY).has(Prayer.JUMUA));
    }

    @Test
    void everyChangeIsReadAtTheNextCall() {
        PrayerTimesProvider p = provider();
        assertEquals(LocalTime.of(13, 0), p.timesFor(TUESDAY).get(Prayer.DHUHR));

        config.put("a.fixed.DHUHR", "13:09");

        assertEquals(LocalTime.of(13, 9), p.timesFor(TUESDAY).get(Prayer.DHUHR));
    }
}