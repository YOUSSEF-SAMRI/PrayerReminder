package com.tawkit.a.provider;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ManualTimesProviderTest {

    private static final LocalDate DAY = LocalDate.of(2026, 11, 21);

    private Map<String, String> validConfig() {
        Map<String, String> c = new HashMap<>();
        c.put("a.time.FAJR", "05:30");
        c.put("a.time.SHURUQ", "07:00");
        c.put("a.time.DHUHR", "13:00");
        c.put("a.time.ASR", "16:00");
        c.put("a.time.MAGHRIB", "18:30");
        c.put("a.time.ISHA", "20:00");
        return c;
    }

    @Test
    void buildsDayTimesFromConfig() {
        ManualTimesProvider provider = new ManualTimesProvider(validConfig()::get);

        DayTimes day = provider.timesFor(DAY);

        assertEquals(DAY, day.date());
        assertEquals(LocalTime.of(5, 30), day.get(Prayer.FAJR));
        assertEquals(LocalTime.of(13, 0), day.get(Prayer.DHUHR));
        assertEquals(LocalTime.of(20, 0), day.get(Prayer.ISHA));
    }

    @Test
    void sameTimesForAnyDate() {
        ManualTimesProvider provider = new ManualTimesProvider(validConfig()::get);

        DayTimes d1 = provider.timesFor(LocalDate.of(2026, 11, 21));
        DayTimes d2 = provider.timesFor(LocalDate.of(2026, 12, 1));

        assertEquals(d1.get(Prayer.ASR), d2.get(Prayer.ASR));
    }

    @Test
    void invalidConfigIsRefusedWithAClearMessage() {
        Map<String, String> config = validConfig();
        config.put("a.time.FAJR", "5h30");
        ManualTimesProvider provider = new ManualTimesProvider(config::get);

        IllegalStateException ex =
                assertThrows(IllegalStateException.class, () -> provider.timesFor(DAY));

        assertTrue(ex.getMessage().contains("FAJR"));
    }

    @Test
    void missingKeyIsRefused() {
        Map<String, String> config = validConfig();
        config.remove("a.time.ISHA");
        ManualTimesProvider provider = new ManualTimesProvider(config::get);

        IllegalStateException ex =
                assertThrows(IllegalStateException.class, () -> provider.timesFor(DAY));

        assertTrue(ex.getMessage().contains("ISHA"));
    }

    @Test
    void errorMessageListsEveryProblem() {
        Map<String, String> config = validConfig();
        config.put("a.time.FAJR", "abc");
        config.put("a.time.ASR", "12:00");   // avant DHUHR
        ManualTimesProvider provider = new ManualTimesProvider(config::get);

        IllegalStateException ex =
                assertThrows(IllegalStateException.class, () -> provider.timesFor(DAY));

        assertTrue(ex.getMessage().contains("FAJR"));
        assertTrue(ex.getMessage().contains("ASR"));
    }
}