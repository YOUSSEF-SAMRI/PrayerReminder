package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class AudioTabTest {

    @TempDir
    Path dir;

    private InMemoryConfig config;
    private AudioTab tab;

    @BeforeEach
    void setUp() {
        assumeFalse(GraphicsEnvironment.isHeadless());
        config = new InMemoryConfig();
        tab = new AudioTab(new FakeAudioPlayer(), new I18n(config));    }

    @Test
    void emptyConfigGivesEmptyPaths() {
        tab.load(config);

        Map<String, String> v = tab.getValues();
        assertEquals(4, v.size());
        assertEquals("", v.get(AudioService.KEY_ADHAN));
        assertEquals("", v.get(AudioService.KEY_IQAMA));
    }

    @Test
    void loadThenGetValuesRoundTrips() {
        config.set(AudioService.KEY_ADHAN, "C:\\sons\\adhan.wav");
        config.set(AudioService.KEY_ADHAN_FAJR, "C:\\sons\\fajr.wav");

        tab.load(config);

        assertEquals("C:\\sons\\adhan.wav", tab.getValues().get(AudioService.KEY_ADHAN));
        assertEquals("C:\\sons\\fajr.wav", tab.getValues().get(AudioService.KEY_ADHAN_FAJR));
    }

    @Test
    void blankPathsAreValid() {
        tab.load(config);

        assertNull(tab.validate());
    }

    @Test
    void missingFileIsRefusedWithTheFieldName() {
        config.set(AudioService.KEY_ADHAN_FAJR, dir.resolve("absent.wav").toString());
        tab.load(config);

        String error = tab.validate();

        assertNotNull(error);
        assertTrue(error.startsWith("Adhan de Fajr"), error);
    }

    @Test
    void notSupportedFormatIsRefused() throws IOException {
        Path ogg = Files.writeString(dir.resolve("adhan.ogg"), "x");
        config.set(AudioService.KEY_ADHAN, ogg.toString());
        tab.load(config);

        assertNotNull(tab.validate());
    }

    @Test
    void existingMp3IsAccepted() throws IOException {
        Path mp3 = Files.writeString(dir.resolve("adhan.mp3"), "x");
        config.set(AudioService.KEY_ADHAN, mp3.toString());
        tab.load(config);

        assertNull(tab.validate());
    }

    @Test
    void existingWavIsAccepted() throws IOException {
        Path wav = Files.writeString(dir.resolve("adhan.wav"), "x");
        config.set(AudioService.KEY_ADHAN, wav.toString());
        tab.load(config);

        assertNull(tab.validate());
    }

    @Test
    void tabOnlyWritesKeysOfModuleC() {
        tab.load(config);

        for (String key : tab.getValues().keySet()) {
            assertTrue(key.startsWith("c."), key);
        }
    }
}