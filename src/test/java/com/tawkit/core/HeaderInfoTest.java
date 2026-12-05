package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeaderInfoTest {

    private InMemoryConfig config;

    @BeforeEach
    void setUp() {
        config = new InMemoryConfig();
    }

    private static Clock at(String isoInstant) {
        return Clock.fixed(Instant.parse(isoInstant), ZoneOffset.UTC);
    }

    @Test
    void emptyConfigGivesDefaultNameAndExactTime() {
        HeaderInfo info = HeaderInfo.compute(config, at("2026-12-05T14:30:12Z"));

        assertEquals("Mosquée", info.mosqueName());
        assertEquals("14:30:12", info.time());
    }

    @Test
    void nameComesFromConfig() {
        config.set(GeneralTab.KEY_NAME, "Mosquée Al Qods");

        HeaderInfo info = HeaderInfo.compute(config, at("2026-12-05T14:30:12Z"));

        assertEquals("Mosquée Al Qods", info.mosqueName());
    }

    @Test
    void blankNameFallsBackToDefault() {
        config.set(GeneralTab.KEY_NAME, "   ");

        HeaderInfo info = HeaderInfo.compute(config, at("2026-12-05T14:30:12Z"));

        assertEquals("Mosquée", info.mosqueName());
    }

    @Test
    void clockOffsetShiftsTheTime() {
        config.set(GeneralTab.KEY_OFFSET, "3");

        HeaderInfo info = HeaderInfo.compute(config, at("2026-12-05T14:30:12Z"));

        assertEquals("14:33:12", info.time());
    }

    @Test
    void clockOffsetCrossingMidnightChangesTheDate() {
        config.set(GeneralTab.KEY_OFFSET, "5");
        config.set(GeneralTab.KEY_LANG, "fr");

        HeaderInfo info = HeaderInfo.compute(config, at("2026-12-05T23:58:00Z"));

        assertEquals("00:03:00", info.time());
        assertTrue(info.gregorianDate().contains("6"), info.gregorianDate()); // le 6 décembre
    }

    @Test
    void hijriOffsetIsPassedToTheCalendar() {
        config.set(HeaderInfo.KEY_HIJRI_OFFSET, "1");
        config.set(GeneralTab.KEY_LANG, "fr");

        HeaderInfo info = HeaderInfo.compute(config, at("2026-12-05T10:00:00Z"));

        assertEquals(HijriCalendar.format(LocalDate.of(2026, 12, 5), 1, "fr"), info.hijriDate());
    }

    @Test
    void arabicLanguageGivesArabicHijriDate() {
        config.set(GeneralTab.KEY_LANG, "ar");

        HeaderInfo info = HeaderInfo.compute(config, at("2026-12-05T10:00:00Z"));

        assertTrue(info.hijriDate().endsWith("هـ"), info.hijriDate());
    }
}