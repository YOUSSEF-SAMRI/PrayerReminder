package com.tawkit.a.service;

import com.tawkit.a.model.Prayer;
import com.tawkit.core.Event;
import com.tawkit.core.EventType;
import java.time.ZonedDateTime;

/** Un événement prévu à un instant précis. */
public record ScheduledEvent(EventType type, Prayer prayer, int minutes, ZonedDateTime time) {

        /** Identifie l'événement de façon unique : sert à ne le publier qu'une fois. */
    public String key() {
        return keyOf(type, prayer, time);
    }

    public static String keyOf(EventType type, Prayer prayer, ZonedDateTime time) {
        return type + "|" + (prayer == null ? "-" : prayer.name()) + "|" + time.toInstant();
    }

    /** Convertit vers l'événement de l'EventBus de Marwa. */
    public Event toEvent() {
        return switch (type) {
            case BEFORE_PRAYER -> Event.beforePrayer(prayer.name(), minutes);
            case PRAYER_TIME, IQAMA, PRAYER_END -> Event.ofPrayer(type, prayer.name());
            case DAY_CHANGED -> Event.dayChanged(time.toLocalDate());
            default -> Event.of(type);
        };
    }
}