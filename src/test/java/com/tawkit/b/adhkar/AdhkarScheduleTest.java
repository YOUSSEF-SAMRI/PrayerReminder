package com.tawkit.b.adhkar;

import com.tawkit.a.model.Prayer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static com.tawkit.b.model.ContentContext.*;
import static org.junit.jupiter.api.Assertions.*;

class AdhkarScheduleTest {

    @Test
    void apresFajrLesAdhkarDuMatinSuiventCeuxDeLaPriere() {
        assertEquals(List.of(AFTER_PRAYER, MORNING),
                AdhkarSchedule.contextsAfter(Optional.of(Prayer.FAJR), true, true));
    }

    @Test
    void unMatinDesactiveEmpecheLAffichageDuMatin() {
        assertEquals(List.of(AFTER_PRAYER),
                AdhkarSchedule.contextsAfter(Optional.of(Prayer.FAJR), false, true));
    }

    @Test
    void apresAsrLesAdhkarDuSoirSuiventCeuxDeLaPriere() {
        assertEquals(List.of(AFTER_PRAYER, EVENING),
                AdhkarSchedule.contextsAfter(Optional.of(Prayer.ASR), true, true));
    }

    @Test
    void unSoirDesactiveEmpecheLAffichageDuSoir() {
        assertEquals(List.of(AFTER_PRAYER),
                AdhkarSchedule.contextsAfter(Optional.of(Prayer.ASR), true, false));
    }

    @Test
    void lesAutresPrieresN_ontQueLesAdhkarDeLaPriere() {
        for (Prayer prayer : new Prayer[] {Prayer.DHUHR, Prayer.JUMUA, Prayer.MAGHRIB, Prayer.ISHA}) {
            assertEquals(List.of(AFTER_PRAYER),
                    AdhkarSchedule.contextsAfter(Optional.of(prayer), true, true), prayer.name());
        }
    }

    @Test
    void shuruqNAPasDAdhanDoncAucuneSerie() {
        assertTrue(AdhkarSchedule.contextsAfter(Optional.of(Prayer.SHURUQ), true, true).isEmpty());
    }

    @Test
    void uneNomDePriereInconnuDonneSeulementLesAdhkarDeLaPriere() {
        assertEquals(List.of(AFTER_PRAYER),
                AdhkarSchedule.contextsAfter(Optional.empty(), true, true));
    }

    @Test
    void unReglageEstActifSaufS_ilVautFalse() {
        MapConfig config = new MapConfig();
        assertTrue(AdhkarSchedule.isEnabled(config, "k"));          // absent

        config.set("k", "true");
        assertTrue(AdhkarSchedule.isEnabled(config, "k"));
        config.set("k", "false");
        assertFalse(AdhkarSchedule.isEnabled(config, "k"));
        config.set("k", " FALSE ");
        assertFalse(AdhkarSchedule.isEnabled(config, "k"));
        config.set("k", "n'importe quoi");
        assertTrue(AdhkarSchedule.isEnabled(config, "k"));
    }

    @Test
    void chaqueSerieALaCleDeSaDuree() {
        assertEquals("b.adhkar.minutes", AdhkarSchedule.minutesKey(AFTER_PRAYER));
        assertEquals("b.adhkar.morning.minutes", AdhkarSchedule.minutesKey(MORNING));
        assertEquals("b.adhkar.evening.minutes", AdhkarSchedule.minutesKey(EVENING));
    }
}