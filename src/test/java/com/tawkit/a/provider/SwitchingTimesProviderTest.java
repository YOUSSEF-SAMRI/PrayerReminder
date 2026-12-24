package com.tawkit.a.provider;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SwitchingTimesProviderTest {

    private static final LocalDate D = LocalDate.of(2026, 12, 8);

    private PrayerTimesProvider providerWithFajr(int hour) {
        Map<Prayer, LocalTime> m = new EnumMap<>(Prayer.class);
        m.put(Prayer.FAJR, LocalTime.of(hour, 0));
        return date -> new DayTimes(date, m);
    }

    private PrayerTimesProvider switching(Map<String, String> config) {
        return new SwitchingTimesProvider(config::get, providerWithFajr(5), providerWithFajr(6));
    }

    @Test
    void manualIsTheDefault() {
        assertEquals(LocalTime.of(5, 0), switching(new HashMap<>()).timesFor(D).get(Prayer.FAJR));
    }

    @Test
    void autoModeUsesTheCalculatedTimes() {
        Map<String, String> config = new HashMap<>();
        config.put("a.mode", "auto");

        assertEquals(LocalTime.of(6, 0), switching(config).timesFor(D).get(Prayer.FAJR));
    }

    @Test
    void theModeIsReadAtEveryCall() {
        Map<String, String> config = new HashMap<>();
        PrayerTimesProvider p = switching(config);

        assertEquals(LocalTime.of(5, 0), p.timesFor(D).get(Prayer.FAJR));
        config.put("a.mode", "auto");
        assertEquals(LocalTime.of(6, 0), p.timesFor(D).get(Prayer.FAJR));
        config.put("a.mode", "manual");
        assertEquals(LocalTime.of(5, 0), p.timesFor(D).get(Prayer.FAJR));
    }
}