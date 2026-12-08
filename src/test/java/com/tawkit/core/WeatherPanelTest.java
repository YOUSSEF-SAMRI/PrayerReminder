package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeatherPanelTest {

    @TempDir
    Path dir;

    private InMemoryConfig config;
    private I18n i18n;

    @BeforeEach
    void setUp() {
        config = new InMemoryConfig();
        i18n = new I18n(config);
    }

    private WeatherService serviceWith(WeatherClient client) {
        WeatherService service = new WeatherService(new SyncEventBus(), config, client,
                new WeatherCache(dir.resolve("weather.json")), Runnable::run, message -> { });
        service.start();
        return service;
    }

    private static Clock at(String day) {
        return Clock.fixed(Instant.parse(day + "T10:00:00Z"), ZoneOffset.UTC);
    }

    @Test
    void todayIsLabelledAndTemperaturesAreRounded() {
        WeatherPanel panel = new WeatherPanel(
                serviceWith((lat, lon) -> WeatherParserTest.SAMPLE), i18n, at("2026-12-06"));

        assertTrue(panel.isVisible());
        assertEquals(i18n.t("weather.today"), panel.dayText(0));
        assertEquals("19° / 8°", panel.tempText(0));
        assertEquals("15° / 9°", panel.tempText(1));
        assertEquals(" ", panel.tempText(2), "il n'y a que 2 jours dans l'exemple");
    }

    @Test
    void withoutAnyDataThePanelHidesItselfAndShowsNoMessage() {
        WeatherPanel panel = new WeatherPanel(
                serviceWith((lat, lon) -> { throw new IOException("pas de réseau"); }), i18n, at("2026-12-06"));

        assertFalse(panel.isVisible());
        assertEquals(" ", panel.dayText(0));
        assertEquals(" ", panel.skyText(0));
    }

    @Test
    void daysAlreadyPassedAreDropped() {
        WeatherPanel panel = new WeatherPanel(
                serviceWith((lat, lon) -> WeatherParserTest.SAMPLE), i18n, at("2026-12-07"));

        assertEquals(i18n.t("weather.today"), panel.dayText(0));
        assertEquals("15° / 9°", panel.tempText(0), "le 6 décembre n'est plus affiché");
        assertEquals(" ", panel.tempText(1));
    }

    @Test
    void textsFollowTheLanguage() {
        WeatherPanel panel = new WeatherPanel(
                serviceWith((lat, lon) -> WeatherParserTest.SAMPLE), i18n, at("2026-12-06"));
        assertEquals("Dégagé", panel.skyText(0));

        config.set(GeneralTab.KEY_LANG, "en");
        panel.refresh();

        assertEquals("Clear", panel.skyText(0));
        assertEquals("Today", panel.dayText(0));
    }
}