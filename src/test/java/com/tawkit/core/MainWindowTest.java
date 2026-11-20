package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.GraphicsEnvironment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** Tests de la fenêtre principale. */
class MainWindowTest {

    @BeforeEach
    void skipIfNoScreen() {
        // Sur une machine sans écran (ex. intégration continue), Swing lève
        // HeadlessException : on ignore alors ces tests au lieu de les faire échouer.
        assumeFalse(GraphicsEnvironment.isHeadless());
    }

    @Test
    void zonesExistent() {
        MainWindow window = new MainWindow();
        assertNotNull(window.getHeaderZone());
        assertNotNull(window.getTableZone());
        assertNotNull(window.getBannerZone());
        assertNotNull(window.getOverlayZone());
    }

    @Test
    void calqueEstCacheParDefaut() {
        MainWindow window = new MainWindow();
        assertFalse(window.getOverlayZone().isVisible());
    }
}