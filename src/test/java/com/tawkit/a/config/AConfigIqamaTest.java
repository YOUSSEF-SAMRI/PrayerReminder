package com.tawkit.a.config;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.Prayer;
import org.junit.jupiter.api.Test;

class AConfigIqamaTest {

    @Test
    void missingValueGivesTheDefaultFromTheSpec() {
        assertEquals(15, AConfig.iqamaDelay(Prayer.FAJR, k -> null));
        assertEquals(15, AConfig.iqamaDelay(Prayer.DHUHR, k -> null));
        assertEquals(15, AConfig.iqamaDelay(Prayer.ASR, k -> null));
        assertEquals(10, AConfig.iqamaDelay(Prayer.MAGHRIB, k -> null));
        assertEquals(15, AConfig.iqamaDelay(Prayer.ISHA, k -> null));
    }

    @Test
    void readsTheKeyOfTheRightPrayer() {
        assertEquals(20, AConfig.iqamaDelay(Prayer.ASR,
                k -> k.equals("a.iqama.ASR") ? "20" : "99"));
    }

    @Test
    void zeroMeansNoIqama() {
        assertEquals(0, AConfig.iqamaDelay(Prayer.FAJR, k -> "0"));
    }

    @Test
    void invalidOrNegativeValuesGiveTheDefault() {
        assertEquals(15, AConfig.iqamaDelay(Prayer.FAJR, k -> "abc"));
        assertEquals(15, AConfig.iqamaDelay(Prayer.FAJR, k -> ""));
        assertEquals(15, AConfig.iqamaDelay(Prayer.FAJR, k -> "-3"));
        assertEquals(10, AConfig.iqamaDelay(Prayer.MAGHRIB, k -> "-3"));
    }

    @Test
    void tooLargeValueIsClamped() {
        assertEquals(120, AConfig.iqamaDelay(Prayer.FAJR, k -> "500"));
    }

    @Test
    void shuruqAndJumuaHaveNoIqamaHere() {
        assertEquals(0, AConfig.iqamaDelay(Prayer.SHURUQ, k -> "15"));
        assertEquals(0, AConfig.iqamaDelay(Prayer.JUMUA, k -> "15"));
    }
}