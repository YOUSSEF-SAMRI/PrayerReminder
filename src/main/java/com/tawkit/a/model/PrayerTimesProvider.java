package com.tawkit.a.model;

import java.time.LocalDate;

public interface PrayerTimesProvider {
    DayTimes timesFor(LocalDate date);
}
