package com.tawkit.core;

import org.junit.jupiter.api.Test;

import java.awt.GraphicsEnvironment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class MainWindowFullscreenTest {

    @Test
    void fullscreenRemovesTheTitleBarAndNormalModeRestoresIt() {
        assumeFalse(GraphicsEnvironment.isHeadless());
        MainWindow window = new MainWindow();

        assertFalse(window.isUndecorated());
        window.setFullscreen(true);
        assertTrue(window.isUndecorated());
        window.setFullscreen(false);
        assertFalse(window.isUndecorated());

        window.dispose();
    }
}