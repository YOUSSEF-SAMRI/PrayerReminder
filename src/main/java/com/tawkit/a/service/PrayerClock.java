package com.tawkit.a.service;

import java.time.Clock;
import java.time.ZonedDateTime;
import java.util.function.IntSupplier;

/** "Maintenant" pour le module A : horloge de l'application plus le décalage réglé par l'admin. */
public final class PrayerClock {

    private final Clock clock;
    private final IntSupplier offsetMinutes;

    public PrayerClock(Clock clock, IntSupplier offsetMinutes) {
        this.clock = clock;
        this.offsetMinutes = offsetMinutes;
    }

    public ZonedDateTime now() {
        return ZonedDateTime.now(clock).plusMinutes(offsetMinutes.getAsInt());
    }
}