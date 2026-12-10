package com.tawkit.a.ui;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PrayerTableModelTest {

    private DayTimes day() {
        Map<Prayer, LocalTime> m = new EnumMap<>(Prayer.class);
        m.put(Prayer.FAJR, LocalTime.of(5, 5));
        m.put(Prayer.SHURUQ, LocalTime.of(7, 0));
        m.put(Prayer.DHUHR, LocalTime.of(13, 0));
        m.put(Prayer.ASR, LocalTime.of(16, 0));
        m.put(Prayer.MAGHRIB, LocalTime.of(18, 30));
        m.put(Prayer.ISHA, LocalTime.of(20, 0));
        return new DayTimes(LocalDate.of(2026, 12, 7), m);
    }

    @Test
    void buildsSixRows() {
        assertEquals(6, PrayerTableModel.build(day(), null, k -> k).size());
    }

    @Test
    void onlyTheNextPrayerIsHighlighted() {
        List<PrayerRow> rows = PrayerTableModel.build(day(), Prayer.ASR, k -> k);

        for (PrayerRow row : rows) {
            assertEquals(row.prayer() == Prayer.ASR, row.highlighted());
        }
    }

    @Test
    void noPrayerHighlightedWhenNextIsNull() {
        List<PrayerRow> rows = PrayerTableModel.build(day(), null, k -> k);

        assertTrue(rows.stream().noneMatch(PrayerRow::highlighted));
    }

    @Test
    void nameComesFromTheTranslationFunction() {
        List<PrayerRow> rows = PrayerTableModel.build(day(), null, k -> "T:" + k);

        assertEquals("T:a.prayer.FAJR", rows.get(0).name());
    }

    @Test
    void timeIsFormattedWithTwoDigits() {
        List<PrayerRow> rows = PrayerTableModel.build(day(), null, k -> k);

        assertEquals("05:05", rows.get(0).time());
    }
}