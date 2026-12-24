package com.tawkit.a.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.Test;

class PrayerClockTest {

    private final Clock fixed = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void noOffsetGivesTheClockTime() {
        PrayerClock c = new PrayerClock(fixed, () -> 0);

        assertEquals(ZonedDateTime.parse("2026-12-10T10:00:00Z"), c.now());
    }

    @Test
    void positiveOffsetMovesTimeForward() {
        PrayerClock c = new PrayerClock(fixed, () -> 5);

        assertEquals(10, c.now().getHour());
        assertEquals(5, c.now().getMinute());
    }

    @Test
    void negativeOffsetCanCrossMidnight() {
        Clock late = Clock.fixed(Instant.parse("2026-12-10T00:02:00Z"), ZoneOffset.UTC);
        PrayerClock c = new PrayerClock(late, () -> -5);

        assertEquals(9, c.now().getDayOfMonth());
    }

    @Test
    void offsetIsReadAtEveryCall() {
        int[] offset = {0};
        PrayerClock c = new PrayerClock(fixed, () -> offset[0]);

        offset[0] = 10;

        assertEquals(10, c.now().getMinute());
    }
}