package com.tawkit.a.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.tawkit.a.config.AConfig;
import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Phase;
import com.tawkit.a.model.Prayer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** L'écran d'adhan précède le compte à rebours vers l'iqama. */
class AdhanPhaseTest {

    private static Phase phaseAt(int delayMinutes, int adhanSeconds, int secondsAfterAdhan) {
        Map<Prayer, LocalTime> times = new EnumMap<>(Prayer.class);
        for (Prayer p : Prayer.dailyPrayers()) {
            times.put(p, LocalTime.of(3 + 3 * p.ordinal(), 0));
        }
        PhaseResolver resolver = new PhaseResolver(date -> new DayTimes(date, times),
                p -> delayMinutes, () -> 30, () -> 10, p -> adhanSeconds);
        ZonedDateTime dhuhr = ZonedDateTime.of(LocalDate.of(2026, 12, 23), LocalTime.of(9, 0),
                ZoneId.of("UTC"));
        return resolver.at(dhuhr.plusSeconds(secondsAfterAdhan)).phase();
    }

    @Test
    void adhanThenCountdownThenIqama() {
        assertEquals(Phase.ADHAN, phaseAt(15, 200, 0));
        assertEquals(Phase.ADHAN, phaseAt(15, 200, 199));
        assertEquals(Phase.ADHAN_TO_IQAMA, phaseAt(15, 200, 200));
        assertEquals(Phase.IQAMA_MESSAGE, phaseAt(15, 200, 900));
    }

    @Test
    void iqamaHasPriorityOverALongAdhan() {
        assertEquals(Phase.IQAMA_MESSAGE, phaseAt(2, 600, 120));
    }

    @Test
    void adhanScreenAloneWhenIqamaIsDisabled() {
        assertEquals(Phase.ADHAN, phaseAt(0, 200, 100));
        assertEquals(Phase.IDLE, phaseAt(0, 200, 200));
    }

    @Test
    void durationUsesSettingThenSoundThenDefault() {
        assertEquals(90, AConfig.adhanSeconds(key -> "90", 200));
        assertEquals(200, AConfig.adhanSeconds(key -> "0", 200));
        assertEquals(180, AConfig.adhanSeconds(key -> "", 0));
    }
}