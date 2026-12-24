package com.tawkit.a.config;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AConfigPhaseTest {

    @Test
    void messageDurationDefaultsToThirtySeconds() {
        assertEquals(30, AConfig.iqamaMessageSeconds(k -> null));
        assertEquals(30, AConfig.iqamaMessageSeconds(k -> "abc"));
    }

    @Test
    void messageDurationIsClamped() {
        assertEquals(5, AConfig.iqamaMessageSeconds(k -> "1"));
        assertEquals(300, AConfig.iqamaMessageSeconds(k -> "9999"));
        assertEquals(45, AConfig.iqamaMessageSeconds(k -> "45"));
    }

    @Test
    void blackoutDefaultsToTenMinutesAndCanBeDisabled() {
        assertEquals(10, AConfig.blackoutMinutes(k -> null));
        assertEquals(0, AConfig.blackoutMinutes(k -> "0"));
        assertEquals(60, AConfig.blackoutMinutes(k -> "500"));
    }
}