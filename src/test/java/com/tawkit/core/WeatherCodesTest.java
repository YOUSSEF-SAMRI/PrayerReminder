package com.tawkit.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class WeatherCodesTest {

    @Test
    void mainCodesMapToTheirFamily() {
        assertEquals("weather.clear", WeatherCodes.key(0));
        assertEquals("weather.partly", WeatherCodes.key(2));
        assertEquals("weather.cloudy", WeatherCodes.key(3));
        assertEquals("weather.rain", WeatherCodes.key(61));
        assertEquals("weather.showers", WeatherCodes.key(81));
        assertEquals("weather.snow", WeatherCodes.key(73));
        assertEquals("weather.storm", WeatherCodes.key(95));
    }

    @Test
    void unknownCodesGiveTheDashInsteadOfAnError() {
        assertEquals("weather.unknown", WeatherCodes.key(-1));
        assertEquals("weather.unknown", WeatherCodes.key(4));
        assertEquals("weather.unknown", WeatherCodes.key(1000));
    }

    @Test
    void everyPossibleCodeHasATextInEveryLanguage() {
        InMemoryConfig config = new InMemoryConfig();
        I18n i18n = new I18n(config);
        for (String lang : I18n.LANGUAGES) {
            config.set(GeneralTab.KEY_LANG, lang);
            for (int code = -1; code <= 100; code++) {
                String text = i18n.t(WeatherCodes.key(code));
                assertFalse(text.startsWith("!"), lang + " : code " + code);
            }
        }
    }
}