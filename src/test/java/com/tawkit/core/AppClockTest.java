package com.tawkit.core;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppClockTest {

    @Test
    void zoneIsUtcAsMoroccoIsOnGmt() {
        assertEquals(ZoneOffset.UTC, AppClock.ZONE);
        assertEquals(ZoneOffset.UTC, AppClock.system().getZone());
    }

    @Test
    void localTimeEqualsUtcTime() {
        Instant instant = Instant.parse("2026-12-05T18:00:00Z");

        assertEquals(18, instant.atZone(AppClock.ZONE).getHour());
    }
}