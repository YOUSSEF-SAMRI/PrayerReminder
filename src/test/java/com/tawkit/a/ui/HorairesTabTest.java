package com.tawkit.a.ui;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.core.I18n;
import com.tawkit.core.PropertiesConfigService;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HorairesTabTest {

    @TempDir
    Path dir;

    private PropertiesConfigService config;
    private HorairesTab tab;

    @BeforeEach
    void setUp() {
        config = new PropertiesConfigService(dir.resolve("config.properties"));
        config.setDefault("a.time.FAJR", "05:30");
        config.setDefault("a.time.SHURUQ", "07:00");
        config.setDefault("a.time.DHUHR", "13:00");
        config.setDefault("a.time.ASR", "16:00");
        config.setDefault("a.time.MAGHRIB", "18:30");
        config.setDefault("a.time.ISHA", "20:00");
        tab = new HorairesTab(new I18n(config));
    }

    @Test
    void theTitleIsTranslated() {
        assertFalse(tab.getTitle().startsWith("!"));
    }

    @Test
    void loadShowsTheCurrentSettingsAndGetValuesReturnsThem() {
        tab.load(config);

        Map<String, String> v = tab.getValues();

        assertEquals("manual", v.get("a.mode"));
        assertEquals("13:00", v.get("a.time.DHUHR"));
        assertEquals("10", v.get("a.iqama.MAGHRIB"));
        assertEquals("10", v.get("a.before.minutes"));
        assertEquals("30", v.get("a.jumua.delay"));
        assertEquals("MOROCCO", v.get("a.method"));
    }

    @Test
    void everySettingOfTheModuleIsReturned() {
        tab.load(config);

        assertEquals(34, tab.getValues().size());
        assertTrue(tab.getValues().keySet().stream().allMatch(k -> k.startsWith("a.")));
    }

    @Test
    void savedValuesComeBackAfterALoad() {
        config.set("a.adjust.ASR", "2");
        config.set("a.fixed.FAJR", "05:40");
        config.set("a.iqama.ISHA", "20");
        config.set("a.jumua.time", "12:30");
        config.set("a.mode", "auto");
        tab.load(config);

        Map<String, String> v = tab.getValues();

        assertEquals("2", v.get("a.adjust.ASR"));
        assertEquals("05:40", v.get("a.fixed.FAJR"));
        assertEquals("20", v.get("a.iqama.ISHA"));
        assertEquals("12:30", v.get("a.jumua.time"));
        assertEquals("auto", v.get("a.mode"));
    }

    @Test
    void theDefaultsPassTheValidation() {
        tab.load(config);

        assertNull(tab.validate());
    }

    @Test
    void autoModePassesTheValidation() {
        config.set("a.mode", "auto");
        tab.load(config);

        assertNull(tab.validate());
    }

    @Test
    void aBadlyFormattedFixedTimeIsRefusedWithTheKeyName() {
        config.set("a.fixed.FAJR", "5h40");
        tab.load(config);

        String error = tab.validate();

        assertNotNull(error);
        assertTrue(error.contains("a.fixed.FAJR"));
    }

    @Test
    void aResultOutOfOrderIsRefused() {
        config.set("a.fixed.ISHA", "17:00");
        tab.load(config);

        String error = tab.validate();

        assertNotNull(error);
        assertTrue(error.contains("ISHA"));
    }

    @Test
    void anInvalidManualTimeIsRefusedInManualMode() {
        config.set("a.time.DHUHR", "25:00");
        tab.load(config);

        String error = tab.validate();

        assertNotNull(error);
        assertTrue(error.contains("DHUHR"));
    }

    @Test
    void anInvalidLatitudeIsRefused() {
        config.set("a.lat", "abc");
        tab.load(config);

        String error = tab.validate();

        assertNotNull(error);
        assertTrue(error.contains("a.lat"));
    }

    @Test
    void aJumuaTimeAfterAsrIsRefused() {
        config.set("a.jumua.time", "16:30");
        tab.load(config);

        String error = tab.validate();

        assertNotNull(error);
        assertTrue(error.contains("JUMUA"));
    }
}