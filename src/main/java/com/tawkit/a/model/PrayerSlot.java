package com.tawkit.a.model;

import java.time.ZonedDateTime;

/** Une prière à un instant précis (date et heure comprises). */
public record PrayerSlot(Prayer prayer, ZonedDateTime time) { }