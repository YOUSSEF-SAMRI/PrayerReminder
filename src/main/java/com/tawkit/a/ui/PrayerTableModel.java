package com.tawkit.a.ui;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Prépare les lignes du tableau. Aucune dépendance à Swing : testable sans écran. */
public final class PrayerTableModel {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private PrayerTableModel() { }

    /**
     * @param next      la prière à surligner, ou null s'il n'y en a pas
     * @param translate transforme une clé de traduction en texte
     */
    public static List<PrayerRow> build(DayTimes day, Prayer next,
                                        Function<String, String> translate) {
        List<PrayerRow> rows = new ArrayList<>();
        for (Prayer p : day.prayers()) {                 // le vendredi : JUMUA à la place de DHUHR
            LocalTime t = day.get(p);
            String time = (t == null) ? "--:--" : t.format(TIME);
            rows.add(new PrayerRow(p, translate.apply(p.i18nKey()), time, p == next));
        }
        return rows;
    }
}