package com.tawkit.b.rotation;

import com.tawkit.a.model.Prayer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static com.tawkit.b.model.ContentContext.*;
import static org.junit.jupiter.api.Assertions.*;

class PrayerContextTrackerTest {

    private MutableClock clock;
    private PrayerContextTracker tracker;

    @BeforeEach
    void preparer() {
        clock = new MutableClock();
        tracker = new PrayerContextTracker(clock, Duration.ofSeconds(60), Duration.ofMinutes(30));
    }

    @Test
    void sansPriereEnCoursLeContexteEstAny() {
        assertEquals(ANY, tracker.currentContext());
    }

    @Test
    void apresLAdhanLeContexteEstAfterAdhan() {
        tracker.onPrayerTime(Prayer.FAJR);

        assertEquals(AFTER_ADHAN, tracker.currentContext());
        clock.advance(Duration.ofSeconds(59));
        assertEquals(AFTER_ADHAN, tracker.currentContext());
    }

    @Test
    void apresLaDureeAfterAdhanOnPasseAvantLIqama() {
        tracker.onPrayerTime(Prayer.DHUHR);
        clock.advance(Duration.ofSeconds(60));

        assertEquals(BEFORE_IQAMA, tracker.currentContext());
        clock.advance(Duration.ofMinutes(10));
        assertEquals(BEFORE_IQAMA, tracker.currentContext());
    }

    @Test
    void aLIqamaOnRevientAAny() {
        tracker.onPrayerTime(Prayer.ASR);
        clock.advance(Duration.ofMinutes(5));

        tracker.onIqama();

        assertEquals(ANY, tracker.currentContext());
    }

    @Test
    void shuruqNAPasDAdhanEtEstIgnore() {
        tracker.onPrayerTime(Prayer.SHURUQ);

        assertEquals(ANY, tracker.currentContext());
    }

    @Test
    void laPriereDuVendrediDeclencheLesMemesContextesQueDhuhr() {
        tracker.onPrayerTime(Prayer.JUMUA);

        assertEquals(AFTER_ADHAN, tracker.currentContext());
        clock.advance(Duration.ofSeconds(60));
        assertEquals(BEFORE_IQAMA, tracker.currentContext());
    }

    @Test
    void siLIqamaEstManqueeOnRevientAAnyApresLeMaximum() {
        tracker.onPrayerTime(Prayer.ISHA);
        clock.advance(Duration.ofMinutes(30));

        assertEquals(ANY, tracker.currentContext());
    }

    @Test
    void chaquePriereRepartDeZero() {
        tracker.onPrayerTime(Prayer.FAJR);
        clock.advance(Duration.ofMinutes(10));
        assertEquals(BEFORE_IQAMA, tracker.currentContext());

        tracker.onPrayerTime(Prayer.DHUHR);

        assertEquals(AFTER_ADHAN, tracker.currentContext());
    }

    @Test
    void unePriereNulleEstRefusee() {
        assertThrows(NullPointerException.class, () -> tracker.onPrayerTime(null));
    }

    @Test
    void desDureesIncoherentesSontRefusees() {
        assertThrows(IllegalArgumentException.class,
                () -> new PrayerContextTracker(clock, Duration.ofMinutes(40), Duration.ofMinutes(30)));
        assertThrows(IllegalArgumentException.class,
                () -> new PrayerContextTracker(clock, Duration.ofSeconds(-1), Duration.ofMinutes(30)));
    }
}