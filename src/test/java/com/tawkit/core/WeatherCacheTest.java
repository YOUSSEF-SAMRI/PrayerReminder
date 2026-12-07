package com.tawkit.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeatherCacheTest {

    @TempDir
    Path dir;

    @Test
    void missingCacheIsEmptyNotAnError() {
        assertTrue(new WeatherCache(dir.resolve("weather.json")).load().isEmpty());
    }

    @Test
    void savedResponseIsReadBackIncludingNonAsciiText() throws IOException {
        WeatherCache cache = new WeatherCache(dir.resolve("sous-dossier").resolve("weather.json"));

        cache.save("{\"ville\":\"Fès مدينة\"}");

        assertEquals("{\"ville\":\"Fès مدينة\"}", cache.load().orElseThrow());
    }

    @Test
    void secondSaveReplacesTheFirstAndLeavesNoTemporaryFile() throws IOException {
        WeatherCache cache = new WeatherCache(dir.resolve("weather.json"));

        cache.save("ancien");
        cache.save("nouveau");

        assertEquals("nouveau", cache.load().orElseThrow());
        assertFalse(Files.exists(dir.resolve("weather.json.tmp")));
    }
}