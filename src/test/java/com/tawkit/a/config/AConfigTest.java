package com.tawkit.a.config;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AConfigTest {

    @Test
    void readsAValidValue() {
        assertEquals(15, AConfig.beforeMinutes(k -> "15"));
    }

    @Test
    void zeroDisablesTheAlert() {
        assertEquals(0, AConfig.beforeMinutes(k -> "0"));
    }

    @Test
    void invalidValuesFallBackToTheDefault() {
        assertEquals(10, AConfig.beforeMinutes(k -> "abc"));
        assertEquals(10, AConfig.beforeMinutes(k -> ""));
        assertEquals(10, AConfig.beforeMinutes(k -> null));
    }

    @Test
    void valuesAreClamped() {
        assertEquals(0, AConfig.beforeMinutes(k -> "-5"));
        assertEquals(120, AConfig.beforeMinutes(k -> "500"));
    }
}