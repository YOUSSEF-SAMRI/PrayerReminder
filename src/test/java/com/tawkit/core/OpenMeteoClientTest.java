package com.tawkit.core;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenMeteoClientTest {

    @Test
    void urlUsesDecimalPointsWhateverTheSystemLanguage() {
        Locale previous = Locale.getDefault();
        Locale.setDefault(Locale.FRANCE);
        try {
            String url = OpenMeteoClient.urlFor(34.0331, -5.0003);

            assertTrue(url.contains("latitude=34.0331"), url);
            assertTrue(url.contains("longitude=-5.0003"), url);
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    void urlAsksForSevenDaysOfTheThreeFieldsTheParserNeeds() {
        String url = OpenMeteoClient.urlFor(0, 0);

        assertTrue(url.contains("forecast_days=7"), url);
        assertTrue(url.contains("weather_code"), url);
        assertTrue(url.contains("temperature_2m_max"), url);
        assertTrue(url.contains("temperature_2m_min"), url);
        assertEquals(1, url.chars().filter(c -> c == '?').count());
    }
}