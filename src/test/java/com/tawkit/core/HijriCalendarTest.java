package com.tawkit.core;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HijriCalendarTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 5);

    @Test
    void conversionGivesTheExpectedHijriYear() {
        HijrahDate h = HijriCalendar.toHijri(DAY, 0);

        assertEquals(1448, h.get(ChronoField.YEAR));
    }

    @Test
    void positiveOffsetGivesTheNextDays() {
        assertEquals(HijriCalendar.toHijri(DAY.plusDays(1), 0), HijriCalendar.toHijri(DAY, 1));
    }

    @Test
    void negativeOffsetGivesThePreviousDays() {
        assertEquals(HijriCalendar.toHijri(DAY.minusDays(2), 0), HijriCalendar.toHijri(DAY, -2));
    }

    @Test
    void offsetIsClampedToTwoDays() {
        assertEquals(HijriCalendar.toHijri(DAY, 2), HijriCalendar.toHijri(DAY, 9));
        assertEquals(HijriCalendar.toHijri(DAY, -2), HijriCalendar.toHijri(DAY, -9));
    }

    @Test
    void latinFormatEndsWithH() {
        String text = HijriCalendar.format(DAY, 0, "fr");

        assertTrue(text.endsWith(" 1448 H"), text);
    }

    @Test
    void arabicFormatUsesArabicMonthAndSuffix() {
        String text = HijriCalendar.format(DAY, 0, "ar");

        assertTrue(text.endsWith(" 1448 هـ"), text);
    }

    @Test
    void everyMonthOfTheYearHasAName() {
        // On parcourt 400 jours : aucune date ne doit faire planter le tableau des mois.
        for (int i = 0; i < 400; i++) {
            LocalDate d = DAY.plusDays(i);
            assertTrue(!HijriCalendar.format(d, 0, "fr").isBlank());
            assertTrue(!HijriCalendar.format(d, 0, "ar").isBlank());
        }
    }
}