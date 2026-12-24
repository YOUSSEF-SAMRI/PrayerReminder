package com.tawkit.a.service;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Phase;
import com.tawkit.a.model.PhaseState;
import com.tawkit.a.model.Prayer;
import com.tawkit.core.AppClock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.ToIntFunction;
import org.junit.jupiter.api.Test;

class PhaseResolverTest {

    private static final LocalDate D = LocalDate.of(2026, 12, 8);

    private Map<Prayer, LocalTime> times() {
        Map<Prayer, LocalTime> m = new EnumMap<>(Prayer.class);
        m.put(Prayer.FAJR, LocalTime.of(6, 0));
        m.put(Prayer.SHURUQ, LocalTime.of(7, 30));
        m.put(Prayer.DHUHR, LocalTime.of(13, 0));
        m.put(Prayer.ASR, LocalTime.of(16, 0));
        m.put(Prayer.MAGHRIB, LocalTime.of(18, 30));
        m.put(Prayer.ISHA, LocalTime.of(20, 0));
        return m;
    }

    /** Délai d'iqama 15 min, message 30 s, écran noir 10 min. */
    private PhaseResolver resolver(Map<Prayer, LocalTime> m, ToIntFunction<Prayer> delay) {
        return new PhaseResolver(date -> new DayTimes(date, m), delay, () -> 30, () -> 10);
    }

    private PhaseResolver resolver() {
        return resolver(times(), p -> 15);
    }

    private ZonedDateTime at(int h, int min, int s) {
        return ZonedDateTime.of(D, LocalTime.of(h, min, s), AppClock.ZONE);
    }

    @Test
    void beforeTheAdhanNothingIsShown() {
        assertEquals(Phase.IDLE, resolver().at(at(12, 59, 59)).phase());
    }

    @Test
    void fromTheAdhanTheCountdownToIqamaIsShown() {
        PhaseState s = resolver().at(at(13, 0, 0));

        assertEquals(Phase.ADHAN_TO_IQAMA, s.phase());
        assertEquals(Prayer.DHUHR, s.prayer());
        assertEquals(at(13, 15, 0), s.end());
    }

    @Test
    void oneSecondBeforeTheIqamaIsStillTheCountdown() {
        assertEquals(Phase.ADHAN_TO_IQAMA, resolver().at(at(13, 14, 59)).phase());
    }

    @Test
    void atTheIqamaTheMessageAppearsForTheConfiguredDuration() {
        assertEquals(Phase.IQAMA_MESSAGE, resolver().at(at(13, 15, 0)).phase());
        assertEquals(Phase.IQAMA_MESSAGE, resolver().at(at(13, 15, 29)).phase());
    }

    @Test
    void afterTheMessageTheBlackoutStartsThenEverythingEnds() {
        assertEquals(Phase.BLACKOUT, resolver().at(at(13, 15, 30)).phase());
        assertEquals(Phase.BLACKOUT, resolver().at(at(13, 25, 29)).phase());
        assertEquals(Phase.IDLE, resolver().at(at(13, 25, 30)).phase());
    }

    @Test
    void restartInTheMiddleOfTheDelayFindsTheRightScreen() {
        // Un resolver tout neuf, sans mémoire, à 13:07:00 : même résultat
        PhaseState s = resolver().at(at(13, 7, 0));

        assertEquals(Phase.ADHAN_TO_IQAMA, s.phase());
        assertEquals(at(13, 15, 0), s.end());
    }

    @Test
    void zeroDelayMeansNoScreenForThatPrayer() {
        PhaseResolver r = resolver(times(), p -> p == Prayer.DHUHR ? 0 : 15);

        assertEquals(Phase.IDLE, r.at(at(13, 5, 0)).phase());
        assertEquals(Phase.ADHAN_TO_IQAMA, r.at(at(16, 5, 0)).phase());
    }

    @Test
    void shuruqNeverHasAnIqamaScreen() {
        assertEquals(Phase.IDLE, resolver().at(at(7, 30, 0)).phase());
    }

    @Test
    void ishaIqamaAfterMidnightIsFoundOnTheNextDay() {
        Map<Prayer, LocalTime> m = times();
        m.put(Prayer.ISHA, LocalTime.of(23, 55));
        PhaseResolver r = resolver(m, p -> 15);
        ZonedDateTime nextDay = ZonedDateTime.of(D.plusDays(1), LocalTime.of(0, 5, 0), AppClock.ZONE);

        PhaseState s = r.at(nextDay);

        assertEquals(Phase.ADHAN_TO_IQAMA, s.phase());
        assertEquals(Prayer.ISHA, s.prayer());
    }

    @Test
    void theMostRecentPrayerWinsWhenWindowsOverlap() {
        Map<Prayer, LocalTime> m = times();
        m.put(Prayer.ASR, LocalTime.of(13, 10));      // Asr dans la fenêtre de Dhuhr
        PhaseResolver r = resolver(m, p -> 15);

        assertEquals(Prayer.ASR, r.at(at(13, 11, 0)).prayer());
    }

    @Test
    void missingTimeIsReportedClearly() {
        Map<Prayer, LocalTime> m = times();
        m.remove(Prayer.ASR);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> resolver(m, p -> 15).at(at(12, 0, 0)));

        assertTrue(ex.getMessage().contains("ASR"));
    }
}