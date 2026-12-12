package com.tawkit.a.provider;

import com.tawkit.a.config.AConfig;
import com.tawkit.a.model.DayTimes;
import java.time.LocalDate;
import java.util.Objects;
import java.util.function.Function;

/** Choisit, à chaque appel, entre les horaires manuels et les horaires calculés (a.mode). */
public final class SwitchingTimesProvider implements PrayerTimesProvider {

    private final Function<String, String> config;
    private final PrayerTimesProvider manual;
    private final PrayerTimesProvider auto;

    public SwitchingTimesProvider(Function<String, String> config,
                                  PrayerTimesProvider manual, PrayerTimesProvider auto) {
        this.config = Objects.requireNonNull(config, "config");
        this.manual = Objects.requireNonNull(manual, "manual");
        this.auto = Objects.requireNonNull(auto, "auto");
    }

    @Override
    public DayTimes timesFor(LocalDate date) {
        return AConfig.isAuto(config) ? auto.timesFor(date) : manual.timesFor(date);
    }
}