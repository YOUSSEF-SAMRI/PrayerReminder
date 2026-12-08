package com.tawkit.core;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WeatherParserTest {

    static final String SAMPLE = """
            {"latitude":34.03,"daily":{
              "time":["2026-12-06","2026-12-07"],
              "weather_code":[1,61],
              "temperature_2m_max":[18.5,15.2],
              "temperature_2m_min":[8.1,9.0]}}""";

    @Test
    void validResponseGivesOneDayPerDate() {
        List<WeatherDay> days = WeatherParser.parse(SAMPLE);

        assertEquals(2, days.size());
        assertEquals(new WeatherDay(LocalDate.of(2026, 12, 6), 1, 18.5, 8.1), days.get(0));
        assertEquals(61, days.get(1).code());
        assertEquals(9.0, days.get(1).min());
    }

    @Test
    void emptyForecastIsRefused() {
        String json = """
                {"daily":{"time":[],"weather_code":[],"temperature_2m_max":[],"temperature_2m_min":[]}}""";

        assertThrows(IllegalArgumentException.class, () -> WeatherParser.parse(json));
    }

    @Test
    void arraysOfDifferentLengthsAreRefused() {
        String json = """
                {"daily":{"time":["2026-12-06","2026-12-07"],"weather_code":[1],
                 "temperature_2m_max":[18.5,15.2],"temperature_2m_min":[8.1,9.0]}}""";

        assertThrows(IllegalArgumentException.class, () -> WeatherParser.parse(json));
    }

    @Test
    void missingFieldIsRefused() {
        String json = """
                {"daily":{"time":["2026-12-06"],"weather_code":[1],"temperature_2m_max":[18.5]}}""";

        assertThrows(IllegalArgumentException.class, () -> WeatherParser.parse(json));
    }

    @Test
    void nullTemperatureIsRefused() {
        String json = """
                {"daily":{"time":["2026-12-06"],"weather_code":[1],
                 "temperature_2m_max":[null],"temperature_2m_min":[8.1]}}""";

        assertThrows(IllegalArgumentException.class, () -> WeatherParser.parse(json));
    }

    @Test
    void badDateIsRefused() {
        String json = """
                {"daily":{"time":["demain"],"weather_code":[1],
                 "temperature_2m_max":[18.5],"temperature_2m_min":[8.1]}}""";

        assertThrows(IllegalArgumentException.class, () -> WeatherParser.parse(json));
    }

    @Test
    void textThatIsNotJsonIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> WeatherParser.parse("<html>erreur 502</html>"));
        assertThrows(IllegalArgumentException.class, () -> WeatherParser.parse(""));
        assertThrows(IllegalArgumentException.class, () -> WeatherParser.parse("{}"));
    }
}