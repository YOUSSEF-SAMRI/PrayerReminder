package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.GraphicsEnvironment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class WeatherTabTest {

    private InMemoryConfig config;
    private WeatherTab tab;

    @BeforeEach
    void setUp() {
        assumeFalse(GraphicsEnvironment.isHeadless());
        config = new InMemoryConfig();
        tab = new WeatherTab(new I18n(config));
    }

    @Test
    void emptyConfigShowsFesAndIsValid() {
        tab.load(config);

        assertEquals("34.0331", tab.getValues().get(WeatherService.KEY_LAT));
        assertEquals("-5.0003", tab.getValues().get(WeatherService.KEY_LON));
        assertNull(tab.validate());
    }

    @Test
    void loadThenGetValuesRoundTrips() {
        config.set(WeatherService.KEY_LAT, "33.5731");
        config.set(WeatherService.KEY_LON, "-7.5898");

        tab.load(config);

        assertEquals("33.5731", tab.getValues().get(WeatherService.KEY_LAT));
        assertEquals("-7.5898", tab.getValues().get(WeatherService.KEY_LON));
        assertNull(tab.validate());
    }

    @Test
    void commaInsteadOfDecimalPointIsRefusedWithTheFieldName() {
        config.set(WeatherService.KEY_LAT, "34,03");
        tab.load(config);

        String error = tab.validate();

        assertNotNull(error);
        assertTrue(error.startsWith("Latitude"), error);
    }

    @Test
    void textAndEmptyValuesAreRefused() {
        config.set(WeatherService.KEY_LAT, "Fès");
        tab.load(config);
        assertNotNull(tab.validate());

        config.set(WeatherService.KEY_LAT, "");
        tab.load(config);
        // load() remplit un champ vide par la valeur de config : ici elle est vide donc le champ aussi
        assertNotNull(tab.validate());

        config.set(WeatherService.KEY_LAT, "NaN");
        tab.load(config);
        assertNotNull(tab.validate());
    }

    @Test
    void outOfRangeValuesAreRefusedWithTheLimit() {
        config.set(WeatherService.KEY_LAT, "91");
        tab.load(config);
        String latError = tab.validate();
        assertTrue(latError.contains("90"), latError);

        config.set(WeatherService.KEY_LAT, "34");
        config.set(WeatherService.KEY_LON, "181");
        tab.load(config);
        String lonError = tab.validate();
        assertTrue(lonError.startsWith("Longitude"), lonError);
        assertTrue(lonError.contains("180"), lonError);
    }

    @Test
    void tabOnlyWritesKeysOfModuleC() {
        tab.load(config);

        for (String key : tab.getValues().keySet()) {
            assertTrue(key.startsWith("c."), key);
        }
    }
}