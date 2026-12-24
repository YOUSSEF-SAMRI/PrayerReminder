package com.tawkit.a.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record DayTimes(LocalDate date, Map<Prayer, LocalTime> times) {

    public DayTimes {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(times, "times");
        Map<Prayer, LocalTime> copy = new EnumMap<>(Prayer.class);
        copy.putAll(times);
        times = copy;
    }

    public LocalTime get(Prayer prayer) {
        return times.get(prayer);
    }

    public boolean has(Prayer prayer) {
        return times.containsKey(prayer);
    }

    /**
     * Les prières affichées ce jour-là, dans l'ordre : Fajr, Shuruq, Dhuhr (ou la prière
     * du vendredi si elle est présente), Asr, Maghrib, Isha. Une prière sans horaire reste
     * dans la liste : c'est à l'appelant de signaler l'horaire manquant.
     */
    public List<Prayer> prayers() {
        List<Prayer> list = new ArrayList<>();
        for (Prayer p : Prayer.dailyPrayers()) {
            list.add(p == Prayer.DHUHR && has(Prayer.JUMUA) ? Prayer.JUMUA : p);
        }
        return list;
    }
}