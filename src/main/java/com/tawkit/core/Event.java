package com.tawkit.core;

import java.time.LocalDate;

/**
 * Événement diffusé sur l'EventBus.
 * prayer : nom de la prière ("FAJR", "DHUHR", "JUMUA"...), null si non applicable.
 * minutes : utilisé par BEFORE_PRAYER, sinon 0.
 * date : utilisé par DAY_CHANGED, sinon null.
 */
public record Event(EventType type, String prayer, int minutes, LocalDate date) {

    public static Event of(EventType type) {
        return new Event(type, null, 0, null);
    }

    public static Event ofPrayer(EventType type, String prayer) {
        return new Event(type, prayer, 0, null);
    }

    public static Event beforePrayer(String prayer, int minutes) {
        return new Event(EventType.BEFORE_PRAYER, prayer, minutes, null);
    }

    public static Event dayChanged(LocalDate date) {
        return new Event(EventType.DAY_CHANGED, null, 0, date);
    }
}