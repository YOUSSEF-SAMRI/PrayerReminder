package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.GraphicsEnvironment;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class GeneralTabTest {

    private InMemoryConfig config;
    private GeneralTab tab;

    @BeforeEach
    void setUp() {
        assumeFalse(GraphicsEnvironment.isHeadless());
        config = new InMemoryConfig();
        tab = new GeneralTab(new I18n(config));    }

    @Test
    void emptyConfigGivesDefaultValues() {
        tab.load(config);

        Map<String, String> v = tab.getValues();
        assertEquals("Mosquée", v.get(GeneralTab.KEY_NAME));
        assertEquals("0", v.get(GeneralTab.KEY_OFFSET));
        assertEquals("fr", v.get(GeneralTab.KEY_LANG));
        assertEquals("dark", v.get(GeneralTab.KEY_THEME));
        assertEquals("80", v.get(GeneralTab.KEY_VOLUME));
    }

    @Test
    void loadThenGetValuesRoundTrips() {
        config.set(GeneralTab.KEY_NAME, "Mosquée Al Qods");
        config.set(GeneralTab.KEY_OFFSET, "-3");
        config.set(GeneralTab.KEY_LANG, "ar");
        config.set(GeneralTab.KEY_THEME, "green");
        config.set(GeneralTab.KEY_VOLUME, "35");

        tab.load(config);

        Map<String, String> v = tab.getValues();
        assertEquals("Mosquée Al Qods", v.get(GeneralTab.KEY_NAME));
        assertEquals("-3", v.get(GeneralTab.KEY_OFFSET));
        assertEquals("ar", v.get(GeneralTab.KEY_LANG));
        assertEquals("green", v.get(GeneralTab.KEY_THEME));
        assertEquals("35", v.get(GeneralTab.KEY_VOLUME));
    }

    @Test
    void outOfRangeValuesAreClamped() {
        config.set(GeneralTab.KEY_OFFSET, "9999");
        config.set(GeneralTab.KEY_VOLUME, "500");

        tab.load(config);

        assertEquals("120", tab.getValues().get(GeneralTab.KEY_OFFSET));
        assertEquals("100", tab.getValues().get(GeneralTab.KEY_VOLUME));
    }

    @Test
    void blankNameIsRejectedByValidation() {
        config.set(GeneralTab.KEY_NAME, "   ");
        tab.load(config);

        assertNotNull(tab.validate());
    }

    @Test
    void validNameIsAccepted() {
        tab.load(config);

        assertNull(tab.validate());
    }

    @Test
    void tabOnlyWritesKeysOfModuleC() {
        tab.load(config);

        for (String key : tab.getValues().keySet()) {
            assertEquals(true, key.startsWith("c."), key);
        }
    }

    @Test
    void hijriOffsetDefaultsToZero() {
        tab.load(config);

        assertEquals("0", tab.getValues().get(HeaderInfo.KEY_HIJRI_OFFSET));
    }

    @Test
    void hijriOffsetRoundTripsAndIsClamped() {
        config.set(HeaderInfo.KEY_HIJRI_OFFSET, "-1");
        tab.load(config);
        assertEquals("-1", tab.getValues().get(HeaderInfo.KEY_HIJRI_OFFSET));

        config.set(HeaderInfo.KEY_HIJRI_OFFSET, "9");
        tab.load(config);
        assertEquals("2", tab.getValues().get(HeaderInfo.KEY_HIJRI_OFFSET), "plafonné à +2");
    }
}