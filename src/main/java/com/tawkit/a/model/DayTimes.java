package com.tawkit.a.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

public record DayTimes(LocalDate date , Map< Prayer , LocalTime> times){

    public DayTimes{
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(times, "times");

        Map<Prayer,LocalTime> copy = new EnumMap<>(Prayer.class);
        copy.putAll(times);
        times = copy ;
        
    }

    public LocalTime get(Prayer prayer){
        return times.get(prayer);
    }

    public boolean has(Prayer prayer){
        return times.containsKey(prayer);
    }
}
