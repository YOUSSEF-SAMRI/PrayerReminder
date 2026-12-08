package com.tawkit.a.config;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.tawkit.a.model.Prayer;

public final class TimeValidator {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private  TimeValidator(){};

    public static List<String> validate(Map< Prayer , String> rawTimes){
        List<String> errors = new ArrayList<>();
        Map<Prayer, LocalTime> parsed = new EnumMap<>(Prayer.class);

        for(Prayer p : Prayer.dailyPrayers()){
            String row = rawTimes.get(p);
            if(row == null || row.isBlank()){
                errors.add(p.name()  + " : horaire manquant");
                continue;
            }
            try{
                parsed.put(p, LocalTime.parse(row.trim() , FORMAT));
            }catch (DateTimeParseException e) {
                errors.add(p.name() + " : format invalide \"" + row + "\" (attendu HH:mm)");
            }
        }   

        Prayer previous = null;
        for (Prayer current : Prayer.dailyPrayers()) {
            LocalTime currentTime = parsed.get(current);
            if (currentTime == null) {
                continue;   // manquante ou illisible : déjà signalée en passe 1
            }
            if (previous != null && !currentTime.isAfter(parsed.get(previous))) {
                errors.add(current.name() + " (" + currentTime + ") doit être après "
                        + previous.name() + " (" + parsed.get(previous) + ")");
            }
            previous = current;
        }

        return errors;
    }
    public static LocalTime parse(String raw) {
        return LocalTime.parse(raw.trim(), FORMAT);
    }
}
