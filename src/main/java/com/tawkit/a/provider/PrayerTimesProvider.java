package com.tawkit.a.provider;

import java.time.LocalDate;

import com.tawkit.a.model.DayTimes;

public interface PrayerTimesProvider {
    DayTimes timesFor(LocalDate date);
}
