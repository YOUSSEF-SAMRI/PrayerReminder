package com.tawkit.a.service;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Phase;
import com.tawkit.a.model.Prayer;
import com.tawkit.a.model.PrayerSlot;
import com.tawkit.a.provider.FridayTimesProvider;
import com.tawkit.a.provider.PrayerTimesProvider;
import com.tawkit.a.ui.PrayerRow;
import com.tawkit.a.ui.PrayerTableModel;
import com.tawkit.core.AppClock;
import com.tawkit.core.EventType;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FridayBehaviourTest {

    private static final LocalDate THURSDAY = LocalDate.of(2026, 12, 10);
    private static final LocalDate FRIDAY = LocalDate.of(2026, 12, 11);

    private PrayerTimesProvider provider() {
        Map<Prayer, LocalTime> m = new EnumMap<>(Prayer.class);
        m.put(Prayer.FAJR, LocalTime.of(6, 0));
        m.put(Prayer.SHURUQ, LocalTime.of(7, 30));
        m.put(Prayer.DHUHR, LocalTime.of(13, 0));
        m.put(Prayer.ASR, LocalTime.of(16, 0));
        m.put(Prayer.MAGHRIB, LocalTime.of(18, 30));
        m.put(Prayer.ISHA, LocalTime.of(20, 0));
        PrayerTimesProvider manual = date -> new DayTimes(date, m);
        return new FridayTimesProvider(manual, k -> k.equals("a.jumua.time") ? "12:30" : null);
    }

    private ZonedDateTime at(LocalDate d, int h, int min, int s) {
        return ZonedDateTime.of(d, LocalTime.of(h, min, s), AppClock.ZONE);
    }

    @Test
    void thursdayTheNextPrayerIsDhuhrBeforeItAndAsrAfter() {
        NextPrayerResolver r = new NextPrayerResolver(provider());

        assertEquals(Prayer.DHUHR, r.next(at(THURSDAY, 12, 0, 0)).prayer());
        assertEquals(Prayer.ASR, r.next(at(THURSDAY, 14, 0, 0)).prayer());
    }

    @Test
    void thursdayNightTheNextIsFajrOfFriday() {
        PrayerSlot slot = new NextPrayerResolver(provider()).next(at(THURSDAY, 21, 0, 0));

        assertEquals(Prayer.FAJR, slot.prayer());
        assertEquals(FRIDAY, slot.time().toLocalDate());
    }

    @Test
    void fridayMorningTheNextPrayerIsJumuaAtItsOwnTime() {
        PrayerSlot slot = new NextPrayerResolver(provider()).next(at(FRIDAY, 8, 0, 0));

        assertEquals(Prayer.JUMUA, slot.prayer());
        assertEquals(LocalTime.of(12, 30), slot.time().toLocalTime());
    }

    @Test
    void fridayAfterJumuaTheNextPrayerIsAsr() {
        assertEquals(Prayer.ASR,
                new NextPrayerResolver(provider()).next(at(FRIDAY, 13, 0, 0)).prayer());
    }

    @Test
    void fridayTableShowsJumuaInsteadOfDhuhr() {
        List<PrayerRow> rows = PrayerTableModel.build(provider().timesFor(FRIDAY),
                Prayer.JUMUA, k -> k);

        assertEquals(6, rows.size());
        assertEquals(Prayer.JUMUA, rows.get(2).prayer());
        assertEquals("12:30", rows.get(2).time());
        assertTrue(rows.get(2).highlighted());
    }

    @Test
    void fridayScheduleHasJumuaEventsAndNoDhuhr() {
        List<ScheduledEvent> events = DaySchedule.build(FRIDAY, provider(), 10,
                p -> 20, 630, AppClock.ZONE);

        ScheduledEvent adhan = events.stream().filter(
                e -> e.type() == EventType.PRAYER_TIME && e.prayer() == Prayer.JUMUA)
                .findFirst().orElseThrow();
        ScheduledEvent iqama = events.stream().filter(
                e -> e.type() == EventType.IQAMA && e.prayer() == Prayer.JUMUA)
                .findFirst().orElseThrow();

        assertEquals(LocalTime.of(12, 30), adhan.time().toLocalTime());
        assertEquals(LocalTime.of(12, 50), iqama.time().toLocalTime());
        assertTrue(events.stream().noneMatch(e -> e.prayer() == Prayer.DHUHR));
    }

    @Test
    void fridayIqamaScreenFollowsJumuaNotDhuhr() {
        PhaseResolver r = new PhaseResolver(provider(), p -> 20, () -> 30, () -> 10);

        assertEquals(Phase.ADHAN_TO_IQAMA, r.at(at(FRIDAY, 12, 35, 0)).phase());
        assertEquals(Prayer.JUMUA, r.at(at(FRIDAY, 12, 35, 0)).prayer());
        assertEquals(Phase.IDLE, r.at(at(FRIDAY, 13, 5, 0)).phase());   // l'heure de Dhuhr : rien
    }
}