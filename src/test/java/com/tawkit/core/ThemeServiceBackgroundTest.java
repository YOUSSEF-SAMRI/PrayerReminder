package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThemeServiceBackgroundTest {

    @TempDir
    Path dir;

    private InMemoryConfig config;
    private JPanel root;
    private JPanel zone;
    private AtomicReference<BufferedImage> received;
    private ThemeService service;

    @BeforeEach
    void setUp() {
        config = new InMemoryConfig();
        root = new JPanel();
        zone = new JPanel();
        root.add(zone);
        received = new AtomicReference<>();
        service = new ThemeService(config, root, received::set);
    }

    @Test
    void validImageIsPassedToTheSinkAndPanelsBecomeTransparent() throws IOException {
        Path png = dir.resolve("fond.png");
        ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "png", png.toFile());
        config.set(BackgroundImage.KEY_IMAGE, png.toString());

        service.apply();

        assertNotNull(received.get());
        assertFalse(zone.isOpaque(), "l'image doit se voir à travers les zones");
    }

    @Test
    void removingTheImageRestoresOpaquePanelsAndTheThemeColor() throws IOException {
        Path png = dir.resolve("fond.png");
        ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "png", png.toFile());
        config.set(BackgroundImage.KEY_IMAGE, png.toString());
        service.apply();

        config.set(BackgroundImage.KEY_IMAGE, "");
        service.apply();

        assertNull(received.get());
        assertTrue(zone.isOpaque());
        assertEquals(Themes.get(Themes.DEFAULT).background(), zone.getBackground());
    }

    @Test
    void missingImageFileFallsBackToTheThemeColorWithoutError() {
        config.set(BackgroundImage.KEY_IMAGE, dir.resolve("absent.png").toString());

        service.apply();

        assertNull(received.get());
        assertTrue(zone.isOpaque());
    }
}