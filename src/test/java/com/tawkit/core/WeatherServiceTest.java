package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeatherServiceTest {

    @TempDir
    Path dir;

    private InMemoryConfig config;
    private SyncEventBus bus;
    private FakeClient client;
    private WeatherCache cache;
    private List<String> warnings;
    private WeatherService service;

    @BeforeEach
    void setUp() {
        config = new InMemoryConfig();
        bus = new SyncEventBus();
        client = new FakeClient();
        cache = new WeatherCache(dir.resolve("weather.json"));
        warnings = new ArrayList<>();
        service = new WeatherService(bus, config, client, cache, Runnable::run, warnings::add);
    }

    @Test
    void successfulUpdateShowsFreshDataAndFillsTheCache() {
        client.response = WeatherParserTest.SAMPLE;

        service.start();

        assertEquals(2, service.current().days().size());
        assertFalse(service.current().fromCache());
        assertTrue(cache.load().isPresent());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void withoutInternetTheLastCacheIsShownAndNothingIsThrown() throws IOException {
        cache.save(WeatherParserTest.SAMPLE);
        client.failure = new IOException("pas de réseau");

        service.start();

        assertEquals(2, service.current().days().size());
        assertTrue(service.current().fromCache());
        assertEquals(LocalDate.of(2026, 12, 6), service.current().days().get(0).date());
    }

    @Test
    void withoutInternetAndWithoutCacheTheForecastIsEmpty() {
        client.failure = new IOException("pas de réseau");

        service.start();

        assertTrue(service.current().days().isEmpty());
        assertFalse(warnings.isEmpty(), "l'échec est signalé à la console, pas à l'écran");
    }

    @Test
    void anInvalidResponseNeverReplacesAGoodCache() throws IOException {
        cache.save(WeatherParserTest.SAMPLE);
        client.response = "<html>erreur 502</html>";

        service.start();

        assertEquals(WeatherParserTest.SAMPLE, cache.load().orElseThrow());
        assertEquals(2, service.current().days().size());
        assertTrue(service.current().fromCache());
    }

    @Test
    void aFailedUpdateKeepsWhatIsAlreadyShown() {
        client.response = WeatherParserTest.SAMPLE;
        service.start();
        client.failure = new IOException("coupure");

        service.refresh();

        assertEquals(2, service.current().days().size());
        assertTrue(service.current().fromCache(), "données gardées, mais plus toutes fraîches");
    }

    @Test
    void dayChangedTriggersAnUpdate() {
        client.response = WeatherParserTest.SAMPLE;

        bus.publish(Event.dayChanged(LocalDate.of(2026, 12, 7)));

        assertEquals(1, client.calls);
        assertEquals(2, service.current().days().size());
    }

    @Test
    void listenersAreNotifiedOnEachNewForecast() {
        client.response = WeatherParserTest.SAMPLE;
        List<Integer> seen = new ArrayList<>();
        service.addChangeListener(() -> seen.add(service.current().days().size()));

        service.start();

        assertEquals(List.of(2), seen);
    }

    @Test
    void configuredCoordinatesAreSentToTheClient() {
        client.response = WeatherParserTest.SAMPLE;
        config.set(WeatherService.KEY_LAT, "33.5731");
        config.set(WeatherService.KEY_LON, "-7.5898");

        service.refresh();

        assertEquals(33.5731, client.lastLat, 0.0001);
        assertEquals(-7.5898, client.lastLon, 0.0001);
    }

    @Test
    void missingOrInvalidCoordinatesFallBackToFes() {
        client.response = WeatherParserTest.SAMPLE;
        config.set(WeatherService.KEY_LAT, "34,03");     // virgule : illisible
        config.set(WeatherService.KEY_LON, "999");        // hors limites

        service.refresh();

        assertEquals(WeatherService.DEFAULT_LAT, client.lastLat, 0.0001);
        assertEquals(WeatherService.DEFAULT_LON, client.lastLon, 0.0001);
    }

    /** Faux client : renvoie une réponse prévue, ou échoue, sans jamais toucher à Internet. */
    private static class FakeClient implements WeatherClient {
        String response;
        IOException failure;
        int calls;
        double lastLat;
        double lastLon;

        @Override
        public String fetch(double latitude, double longitude) throws IOException {
            calls++;
            lastLat = latitude;
            lastLon = longitude;
            if (failure != null) {
                throw failure;
            }
            return response;
        }
    }
    @Test
    void changingTheLocationTriggersAnUpdate() {
        PropertiesConfigService real = new PropertiesConfigService(dir.resolve("config.properties"));
        client.response = WeatherParserTest.SAMPLE;
        new WeatherService(bus, real, client, cache, Runnable::run, warnings::add);

        real.set(WeatherService.KEY_LAT, "33.5731");

        assertEquals(1, client.calls);
        assertEquals(33.5731, client.lastLat, 0.0001);
    }
}