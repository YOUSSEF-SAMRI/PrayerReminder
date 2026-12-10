package com.tawkit.a.provider;

import com.tawkit.a.config.TimeValidator;
import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

public class ManualTimesProvider implements PrayerTimesProvider {

    private static final String KEY_PREFIX = "a.time.";

    private final Function<String, String> configReader;

    public ManualTimesProvider(Function<String, String> configReader) {
        this.configReader = Objects.requireNonNull(configReader, "configReader");
    }

    @Override
    public DayTimes timesFor(LocalDate date) {
        // 1. Lire a.time.<NOM> pour chaque prière du jour
        Map<Prayer, String> raw = new EnumMap<>(Prayer.class);
        for (Prayer p : Prayer.dailyPrayers()) {
            raw.put(p, configReader.apply(KEY_PREFIX + p.name()));
        }

        // 2. Valider : un horaire invalide est refusé avec un message clair
        List<String> errors = TimeValidator.validate(raw);
        if (!errors.isEmpty()) {
            throw new IllegalStateException(String.join("\n", errors));
        }

        // 3. Parser (on sait maintenant que tout est valide) et construire le DayTimes
        Map<Prayer, LocalTime> times = new EnumMap<>(Prayer.class);
        for (Prayer p : Prayer.dailyPrayers()) {
            times.put(p, TimeValidator.parse(raw.get(p)));
        }
        return new DayTimes(date, times);
    }
}