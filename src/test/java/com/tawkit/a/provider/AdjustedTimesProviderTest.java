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

class AdjustedTimesProviderTest {

    private static final LocalDate D = LocalDate.of(2026, 12, 8);

    private final Map<String, String> config = new HashMap<>();

    private PrayerTimesProvider base() {
        Map<Prayer, LocalTime> m = new EnumMap<>(Prayer.class);
        m.put(Prayer.FAJR, LocalTime.of(6, 0));
        m.put(Prayer.SHURUQ, LocalTime.of(7, 30));
        m.put(Prayer.DHUHR, LocalTime.of(13, 0));
        m.put(Prayer.ASR, LocalTime.of(16, 0));
        m.put(Prayer.MAGHRIB, LocalTime.of(18, 30));
        m.put(Prayer.ISHA, LocalTime.of(20, 0));
        return date -> new DayTimes(date, m);
    }

    private DayTimes adjusted() {
        return new AdjustedTimesProvider(base(), config::get).timesFor(D);
    }

    @Test
    void withoutSettingsTheTimesAreUnchanged() {
        DayTimes day = adjusted();

        assertEquals(D, day.date());
        assertEquals(LocalTime.of(6, 0), day.get(Prayer.FAJR));
        assertEquals(LocalTime.of(20, 0), day.get(Prayer.ISHA));
    }

    @Test
    void aPositiveAdjustmentMovesOnlyThatPrayer() {
        config.put("a.adjust.ASR", "2");

        DayTimes day = adjusted();

        assertEquals(LocalTime.of(16, 2), day.get(Prayer.ASR));
        assertEquals(LocalTime.of(13, 0), day.get(Prayer.DHUHR));
        assertEquals(LocalTime.of(18, 30), day.get(Prayer.MAGHRIB));
    }

    @Test
    void aNegativeAdjustmentAndAPlusSignAreAccepted() {
        config.put("a.adjust.FAJR", "-3");
        config.put("a.adjust.ISHA", "+5");

        DayTimes day = adjusted();

        assertEquals(LocalTime.of(5, 57), day.get(Prayer.FAJR));
        assertEquals(LocalTime.of(20, 5), day.get(Prayer.ISHA));
    }

    @Test
    void theLimitsOfThirtyMinutesAreAccepted() {
        config.put("a.adjust.FAJR", "-30");
        config.put("a.adjust.ISHA", "30");

        DayTimes day = adjusted();

        assertEquals(LocalTime.of(5, 30), day.get(Prayer.FAJR));
        assertEquals(LocalTime.of(20, 30), day.get(Prayer.ISHA));
    }

    @Test
    void aFixedTimeOverridesTheTimeAndIgnoresTheAdjustment() {
        config.put("a.fixed.DHUHR", "13:07");
        config.put("a.adjust.DHUHR", "10");

        assertEquals(LocalTime.of(13, 7), adjusted().get(Prayer.DHUHR));
    }

    @Test
    void blankValuesChangeNothing() {
        config.put("a.adjust.ASR", "  ");
        config.put("a.fixed.ASR", "");

        assertEquals(LocalTime.of(16, 0), adjusted().get(Prayer.ASR));
    }

    @Test
    void anAdjustmentOutOfRangeIsRefusedWithTheKeyName() {
        config.put("a.adjust.ASR", "31");

        IllegalStateException ex = assertThrows(IllegalStateException.class, this::adjusted);

        assertTrue(ex.getMessage().contains("a.adjust.ASR"));
    }

    @Test
    void aNonNumericAdjustmentIsRefused() {
        config.put("a.adjust.ASR", "deux");

        IllegalStateException ex = assertThrows(IllegalStateException.class, this::adjusted);

        assertTrue(ex.getMessage().contains("a.adjust.ASR"));
    }

    @Test
    void aBadlyFormattedFixedTimeIsRefused() {
        config.put("a.fixed.FAJR", "5h40");

        IllegalStateException ex = assertThrows(IllegalStateException.class, this::adjusted);

        assertTrue(ex.getMessage().contains("a.fixed.FAJR"));
    }

    @Test
    void aResultOutOfOrderIsRefused() {
        config.put("a.fixed.ISHA", "17:00");          // avant Maghrib (18:30)

        IllegalStateException ex = assertThrows(IllegalStateException.class, this::adjusted);

        assertTrue(ex.getMessage().contains("ISHA"));
    }

    @Test
    void anAdjustmentCrossingMidnightIsRefusedInsteadOfWrappingAround() {
        Map<Prayer, LocalTime> m = new EnumMap<>(Prayer.class);
        m.put(Prayer.FAJR, LocalTime.of(6, 0));
        m.put(Prayer.SHURUQ, LocalTime.of(7, 30));
        m.put(Prayer.DHUHR, LocalTime.of(13, 0));
        m.put(Prayer.ASR, LocalTime.of(16, 0));
        m.put(Prayer.MAGHRIB, LocalTime.of(18, 30));
        m.put(Prayer.ISHA, LocalTime.of(23, 50));
        config.put("a.adjust.ISHA", "20");            // 23:50 + 20 min = 00:10 (la veille !)

        assertThrows(IllegalStateException.class,
                () -> new AdjustedTimesProvider(date -> new DayTimes(date, m), config::get).timesFor(D));
    }
}