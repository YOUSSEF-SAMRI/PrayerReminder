package com.tawkit.a.config;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AConfigModeTest {

    @Test
    void autoIsRecognisedWhateverTheCase() {
        assertTrue(AConfig.isAuto(k -> "auto"));
        assertTrue(AConfig.isAuto(k -> " AUTO "));
    }

    @Test
    void manualAndAnythingElseMeansManual() {
        assertFalse(AConfig.isAuto(k -> "manual"));
        assertFalse(AConfig.isAuto(k -> null));
        assertFalse(AConfig.isAuto(k -> ""));
        assertFalse(AConfig.isAuto(k -> "n'importe quoi"));
    }
}