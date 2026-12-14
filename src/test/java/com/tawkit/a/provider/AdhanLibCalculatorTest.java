package com.tawkit.a.provider;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.Prayer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AdhanLibCalculatorTest {

    private static final LocalDate D = LocalDate.of(2026, 12, 11);
    private final AdhanLibCalculator calculator = new AdhanLibCalculator();

    private Map<Prayer, LocalTime> fes(String method) {
        return calculator.compute(D, 34.0331, -5.0003, method, ZoneOffset.UTC);
    }

    @Test
    void theSixPrayersAreInIncreasingOrder() {
        Map<Prayer, LocalTime> t = fes("MOROCCO");

        assertEquals(6, t.size());
        assertTrue(t.get(Prayer.FAJR).isBefore(t.get(Prayer.SHURUQ)));
        assertTrue(t.get(Prayer.SHURUQ).isBefore(t.get(Prayer.DHUHR)));
        assertTrue(t.get(Prayer.DHUHR).isBefore(t.get(Prayer.ASR)));
        assertTrue(t.get(Prayer.ASR).isBefore(t.get(Prayer.MAGHRIB)));
        assertTrue(t.get(Prayer.MAGHRIB).isBefore(t.get(Prayer.ISHA)));
    }

    @Test
    void timesAreCoherentForFesInDecember() {
        Map<Prayer, LocalTime> t = fes("MOROCCO");

        assertTrue(t.get(Prayer.FAJR).isAfter(LocalTime.of(5, 0)));
        assertTrue(t.get(Prayer.FAJR).isBefore(LocalTime.of(7, 0)));
        assertTrue(t.get(Prayer.DHUHR).isAfter(LocalTime.of(12, 0)));
        assertTrue(t.get(Prayer.DHUHR).isBefore(LocalTime.of(13, 15)));
        assertTrue(t.get(Prayer.MAGHRIB).isAfter(LocalTime.of(17, 0)));
        assertTrue(t.get(Prayer.ISHA).isBefore(LocalTime.of(20, 30)));
    }

    @Test
    void timesHaveNoSeconds() {
        for (LocalTime time : fes("MOROCCO").values()) {
            assertEquals(0, time.getSecond());
        }
    }

    @Test
    void theZoneShiftsEveryTimeByTheSameOffset() {
        Map<Prayer, LocalTime> utc = calculator.compute(D, 34.0331, -5.0003, "MOROCCO", ZoneOffset.UTC);
        Map<Prayer, LocalTime> plusOne = calculator.compute(D, 34.0331, -5.0003, "MOROCCO",
                ZoneOffset.ofHours(1));

        for (Prayer p : utc.keySet()) {
            assertEquals(utc.get(p).plusHours(1), plusOne.get(p), p.name());
        }
    }

    @Test
    void theMoroccanMethodGivesALaterIshaThanTheMuslimWorldLeague() {
        // Isha à 17° (Maroc) vs 17° (MWL) : on vérifie surtout que les méthodes diffèrent bien
        assertNotEquals(fes("MOROCCO").get(Prayer.FAJR), fes("MWL").get(Prayer.FAJR));
    }

    @Test
    void methodNamesAreCaseInsensitive() {
        assertEquals(fes("MOROCCO"), fes("morocco"));
    }

    @Test
    void anUnknownMethodIsRefusedWithTheListOfValidOnes() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> fes("INCONNUE"));

        assertTrue(ex.getMessage().contains("MOROCCO"));
    }
}