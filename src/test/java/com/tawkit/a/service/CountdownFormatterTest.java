package com.tawkit.a.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class CountdownFormatterTest {

    @Test
    void zeroGivesAllZeros() {
        assertEquals("00:00:00", CountdownFormatter.format(Duration.ZERO));
    }

    @Test
    void secondsOnly() {
        assertEquals("00:00:59", CountdownFormatter.format(Duration.ofSeconds(59)));
    }

    @Test
    void hoursMinutesSeconds() {
        assertEquals("01:01:01", CountdownFormatter.format(Duration.ofSeconds(3661)));
    }

    @Test
    void justUnderOneDay() {
        assertEquals("23:59:59", CountdownFormatter.format(Duration.ofSeconds(86399)));
    }

    @Test
    void negativeDurationNeverShowsAMinusSign() {
        assertEquals("00:00:00", CountdownFormatter.format(Duration.ofSeconds(-5)));
    }

    @Test
    void fractionOfSecondIsRoundedUp() {
        assertEquals("00:00:01", CountdownFormatter.format(Duration.ofMillis(400)));
    }
}