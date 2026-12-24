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

class FridayTimesProviderTest {

    private static final LocalDate THURSDAY = LocalDate.of(2026, 12, 10);
    private static final LocalDate FRIDAY = LocalDate.of(2026, 12, 11);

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

    private FridayTimesProvider provider(String jumuaTime) {
        Map<String, String> config = new HashMap<>();
        if (jumuaTime != null) {
            config.put("a.jumua.time", jumuaTime);
        }
        return new FridayTimesProvider(base(), config::get);
    }

    @Test
    void thursdayIsUnchangedAndShowsDhuhr() {
        DayTimes day = provider("12:30").timesFor(THURSDAY);

        assertFalse(day.has(Prayer.JUMUA));
        assertTrue(day.prayers().contains(Prayer.DHUHR));
    }

    @Test
    void fridayShowsJumuaWithTheConfiguredTime() {
        DayTimes day = provider("12:30").timesFor(FRIDAY);

        assertEquals(LocalTime.of(12, 30), day.get(Prayer.JUMUA));
        assertTrue(day.prayers().contains(Prayer.JUMUA));
        assertFalse(day.prayers().contains(Prayer.DHUHR));
    }

    @Test
    void blankTimeFallsBackToDhuhr() {
        assertEquals(LocalTime.of(13, 0), provider(null).timesFor(FRIDAY).get(Prayer.JUMUA));
        assertEquals(LocalTime.of(13, 0), provider("  ").timesFor(FRIDAY).get(Prayer.JUMUA));
    }

    @Test
    void invalidFormatIsRefusedWithAClearMessage() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> provider("12h30").timesFor(FRIDAY));

        assertTrue(ex.getMessage().contains("JUMUA"));
    }

    @Test
    void jumuaBeforeShuruqIsRefused() {
        assertThrows(IllegalStateException.class, () -> provider("07:00").timesFor(FRIDAY));
    }

    @Test
    void jumuaAfterAsrIsRefused() {
        assertThrows(IllegalStateException.class, () -> provider("16:30").timesFor(FRIDAY));
    }

    @Test
    void anInvalidFridayConfigDoesNotAffectOtherDays() {
        assertDoesNotThrow(() -> provider("abc").timesFor(THURSDAY));
    }
}