package com.tawkit.a.service;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class CountdownControllerTest {

    private final AtomicInteger calls = new AtomicInteger();

    private CountdownController controller() {
        Map<Prayer, LocalTime> m = new EnumMap<>(Prayer.class);
        m.put(Prayer.FAJR, LocalTime.of(5, 30));
        m.put(Prayer.SHURUQ, LocalTime.of(7, 0));
        m.put(Prayer.DHUHR, LocalTime.of(13, 0));
        m.put(Prayer.ASR, LocalTime.of(16, 0));
        m.put(Prayer.MAGHRIB, LocalTime.of(18, 30));
        m.put(Prayer.ISHA, LocalTime.of(20, 0));
        return new CountdownController(new NextPrayerResolver(date -> {
            calls.incrementAndGet();
            return new DayTimes(date, m);
        }));
    }

    private ZonedDateTime at(int h, int min, int s) {
        return ZonedDateTime.of(2026, 12, 10, h, min, s, 0, ZoneOffset.UTC);
    }

    @Test
    void showsNextPrayerAndRemainingTime() {
        CountdownController.View v = controller().tick(at(12, 0, 0));

        assertEquals(Prayer.DHUHR, v.prayer());
        assertEquals("01:00:00", v.text());
    }

    @Test
    void doesNotRecomputeWhileTheSlotIsNotPassed() {
        CountdownController c = controller();
        c.tick(at(12, 0, 0));
        int afterFirst = calls.get();

        c.tick(at(12, 0, 1));
        c.tick(at(12, 0, 2));

        assertEquals(afterFirst, calls.get());
    }

    @Test
    void switchesToTheFollowingPrayerWhenTheTimeArrives() {
        CountdownController c = controller();
        c.tick(at(12, 59, 59));

        CountdownController.View v = c.tick(at(13, 0, 0));

        assertEquals(Prayer.ASR, v.prayer());
    }

    @Test
    void recomputesWhenTheClockGoesBackwards() {
        CountdownController c = controller();
        c.tick(at(15, 0, 0));

        CountdownController.View v = c.tick(at(12, 0, 0));

        assertEquals(Prayer.DHUHR, v.prayer());
    }

    @Test
    void invalidateForcesANewComputation() {
        CountdownController c = controller();
        c.tick(at(12, 0, 0));
        int before = calls.get();

        c.invalidate();
        c.tick(at(12, 0, 1));

        assertTrue(calls.get() > before);
    }
}