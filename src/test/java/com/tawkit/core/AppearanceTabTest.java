package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class AppearanceTabTest {

    @TempDir
    Path dir;

    private InMemoryConfig config;
    private AppearanceTab tab;

    @BeforeEach
    void setUp() {
        assumeFalse(GraphicsEnvironment.isHeadless());
        config = new InMemoryConfig();
        tab = new AppearanceTab(new I18n(config));    }

    @Test
    void emptyConfigGivesNoImage() {
        tab.load(config);

        assertEquals("", tab.getValues().get(BackgroundImage.KEY_IMAGE));
        assertNull(tab.validate());
    }

    @Test
    void loadThenGetValuesRoundTrips() {
        config.set(BackgroundImage.KEY_IMAGE, "C:\\images\\fond.png");

        tab.load(config);

        assertEquals("C:\\images\\fond.png", tab.getValues().get(BackgroundImage.KEY_IMAGE));
    }

    @Test
    void oversizedImageIsRefusedWithAMessage() throws IOException {
        Path big = dir.resolve("gros.png");
        Files.write(big, new byte[(int) BackgroundImage.MAX_BYTES + 1]);
        config.set(BackgroundImage.KEY_IMAGE, big.toString());
        tab.load(config);

        String error = tab.validate();

        assertNotNull(error);
        assertTrue(error.contains("trop lourde"), error);
    }

    @Test
    void validImageIsAccepted() throws IOException {
        Path png = dir.resolve("fond.png");
        ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "png", png.toFile());
        config.set(BackgroundImage.KEY_IMAGE, png.toString());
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
    @Test
    void fullscreenIsOffByDefault() {
        tab.load(config);

        assertEquals("false", tab.getValues().get(FullscreenService.KEY_FULLSCREEN));
    }

    @Test
    void fullscreenChoiceRoundTrips() {
        config.set(FullscreenService.KEY_FULLSCREEN, "true");

        tab.load(config);

        assertEquals("true", tab.getValues().get(FullscreenService.KEY_FULLSCREEN));
    }
}