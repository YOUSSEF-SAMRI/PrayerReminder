package com.tawkit.a.provider;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AutoTimesProviderTest {

    private static final LocalDate D = LocalDate.of(2026, 12, 8);

    /** Faux calculateur : enregistre ce qu'on lui demande. */
    private static class FakeCalculator implements AstroCalculator {
        int calls;
        double lat;
        double lon;
        String method;
        Map<Prayer, LocalTime> answer = valid();

        @Override
        public Map<Prayer, LocalTime> compute(LocalDate date, double latitude, double longitude,
                                              String m, ZoneId zone) {
            calls++;
            lat = latitude;
            lon = longitude;
            method = m;
            return answer;
        }

        static Map<Prayer, LocalTime> valid() {
            Map<Prayer, LocalTime> map = new EnumMap<>(Prayer.class);
            map.put(Prayer.FAJR, LocalTime.of(6, 0));
            map.put(Prayer.SHURUQ, LocalTime.of(7, 30));
            map.put(Prayer.DHUHR, LocalTime.of(13, 0));
            map.put(Prayer.ASR, LocalTime.of(16, 0));
            map.put(Prayer.MAGHRIB, LocalTime.of(18, 30));
            map.put(Prayer.ISHA, LocalTime.of(20, 0));
            return map;
        }
    }

    private final FakeCalculator calculator = new FakeCalculator();
    private final Map<String, String> config = new HashMap<>();

    private AutoTimesProvider provider() {
        return new AutoTimesProvider(calculator, config::get, ZoneOffset.UTC);
    }

    @Test
    void buildsDayTimesFromTheCalculator() {
        DayTimes day = provider().timesFor(D);

        assertEquals(D, day.date());
        assertEquals(LocalTime.of(13, 0), day.get(Prayer.DHUHR));
    }

    @Test
    void usesFesAndTheMoroccanMethodByDefault() {
        provider().timesFor(D);

        assertEquals(34.0331, calculator.lat, 0.0001);
        assertEquals(-5.0003, calculator.lon, 0.0001);
        assertEquals("MOROCCO", calculator.method);
    }

    @Test
    void readsTheConfiguredLocationAndMethod() {
        config.put("a.lat", "35.7595");
        config.put("a.lon", "-5.8340");
        config.put("a.method", "mwl");

        provider().timesFor(D);

        assertEquals(35.7595, calculator.lat, 0.0001);
        assertEquals(-5.8340, calculator.lon, 0.0001);
        assertEquals("mwl", calculator.method);
    }

    @Test
    void acceptsADecimalComma() {
        config.put("a.lat", "35,7595");

        provider().timesFor(D);

        assertEquals(35.7595, calculator.lat, 0.0001);
    }

    @Test
    void anInvalidLatitudeIsRefusedWithAClearMessage() {
        config.put("a.lat", "abc");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> provider().timesFor(D));

        assertTrue(ex.getMessage().contains("a.lat"));
    }

    @Test
    void outOfRangeCoordinatesAreRefused() {
        config.put("a.lat", "95");
        assertThrows(IllegalStateException.class, () -> provider().timesFor(D));

        config.put("a.lat", "34");
        config.put("a.lon", "200");
        assertThrows(IllegalStateException.class, () -> provider().timesFor(D));

        config.put("a.lon", "NaN");
        assertThrows(IllegalStateException.class, () -> provider().timesFor(D));
    }

    @Test
    void anIncoherentCalculationIsRefused() {
        calculator.answer.put(Prayer.DHUHR, LocalTime.of(5, 0));   // avant Fajr

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> provider().timesFor(D));

        assertTrue(ex.getMessage().contains("DHUHR"));
    }

    @Test
    void anUnknownMethodBecomesAClearIllegalState() {
        AstroCalculator strict = (date, lat, lon, method, zone) -> {
            throw new IllegalArgumentException("Méthode de calcul inconnue : \"" + method + "\"");
        };
        AutoTimesProvider p = new AutoTimesProvider(strict, config::get, ZoneOffset.UTC);

        assertThrows(IllegalStateException.class, () -> p.timesFor(D));
    }

    @Test
    void theResultIsCachedForTheSameDayAndSettings() {
        AutoTimesProvider p = provider();

        p.timesFor(D);
        p.timesFor(D);
        p.timesFor(D);

        assertEquals(1, calculator.calls);
    }

    @Test
    void aNewDayOrNewSettingsTriggerANewCalculation() {
        AutoTimesProvider p = provider();
        p.timesFor(D);

        p.timesFor(D.plusDays(1));
        assertEquals(2, calculator.calls);

        config.put("a.lat", "35");
        p.timesFor(D);
        assertEquals(3, calculator.calls);
    }
}