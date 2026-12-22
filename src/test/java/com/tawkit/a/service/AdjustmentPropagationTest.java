package com.tawkit.a.service;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Phase;
import com.tawkit.a.model.Prayer;
import com.tawkit.a.model.PrayerSlot;
import com.tawkit.a.provider.AdjustedTimesProvider;
import com.tawkit.a.provider.FridayTimesProvider;
import com.tawkit.a.provider.PrayerTimesProvider;
import com.tawkit.core.AppClock;
import com.tawkit.core.EventType;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AdjustmentPropagationTest {

    private static final LocalDate TUESDAY = LocalDate.of(2026, 12, 8);
    private static final LocalDate FRIDAY = LocalDate.of(2026, 12, 11);

    private final Map<String, String> config = new HashMap<>();

    private PrayerTimesProvider chain() {
        Map<Prayer, LocalTime> m = new EnumMap<>(Prayer.class);
        m.put(Prayer.FAJR, LocalTime.of(6, 0));
        m.put(Prayer.SHURUQ, LocalTime.of(7, 30));
        m.put(Prayer.DHUHR, LocalTime.of(13, 0));
        m.put(Prayer.ASR, LocalTime.of(16, 0));
        m.put(Prayer.MAGHRIB, LocalTime.of(18, 30));
        m.put(Prayer.ISHA, LocalTime.of(20, 0));
        PrayerTimesProvider manual = date -> new DayTimes(date, m);
        return new FridayTimesProvider(new AdjustedTimesProvider(manual, config::get), config::get);
    }

    private ScheduledEvent find(List<ScheduledEvent> events, EventType type, Prayer prayer) {
        return events.stream().filter(e -> e.type() == type && e.prayer() == prayer)
                .findFirst().orElseThrow();
    }

    private ZonedDateTime at(LocalDate d, int h, int min, int s) {
        return ZonedDateTime.of(d, LocalTime.of(h, min, s), AppClock.ZONE);
    }

    @Test
    void plusTwoMovesTheAdhanTheAlertAndTheIqamaByTwoMinutes() {
        List<ScheduledEvent> before = DaySchedule.build(TUESDAY, chain(), 10, p -> 15, 630, AppClock.ZONE);
        config.put("a.adjust.ASR", "2");
        List<ScheduledEvent> after = DaySchedule.build(TUESDAY, chain(), 10, p -> 15, 630, AppClock.ZONE);

        for (EventType type : new EventType[] {EventType.BEFORE_PRAYER, EventType.PRAYER_TIME,
                EventType.IQAMA, EventType.PRAYER_END}) {
            Duration shift = Duration.between(find(before, type, Prayer.ASR).time(),
                    find(after, type, Prayer.ASR).time());
            assertEquals(Duration.ofMinutes(2), shift, type.name());
        }
        // les autres prières ne bougent pas
        assertEquals(find(before, EventType.PRAYER_TIME, Prayer.DHUHR).time(),
                find(after, EventType.PRAYER_TIME, Prayer.DHUHR).time());
    }

    @Test
    void theCountdownAndTheNextPrayerFollowTheAdjustment() {
        config.put("a.adjust.ASR", "2");

        PrayerSlot slot = new NextPrayerResolver(chain()).next(at(TUESDAY, 14, 0, 0));

        assertEquals(Prayer.ASR, slot.prayer());
        assertEquals(LocalTime.of(16, 2), slot.time().toLocalTime());
    }

    @Test
    void theIqamaScreenFollowsTheAdjustment() {
        config.put("a.adjust.ASR", "2");
        PhaseResolver phases = new PhaseResolver(chain(), p -> 15, () -> 30, () -> 10);

        assertEquals(Phase.IDLE, phases.at(at(TUESDAY, 16, 1, 0)).phase());
        assertEquals(Phase.ADHAN_TO_IQAMA, phases.at(at(TUESDAY, 16, 2, 0)).phase());
    }

    @Test
    void fridayJumuaFollowsTheAdjustedDhuhrWhenNoExplicitTime() {
        config.put("a.adjust.DHUHR", "3");               // a.jumua.time vide : reprend Dhuhr

        assertEquals(LocalTime.of(13, 3), chain().timesFor(FRIDAY).get(Prayer.JUMUA));
    }

    @Test
    void fridayExplicitJumuaTimeIsNotAffectedByTheDhuhrAdjustment() {
        config.put("a.adjust.DHUHR", "3");
        config.put("a.jumua.time", "12:30");

        assertEquals(LocalTime.of(12, 30), chain().timesFor(FRIDAY).get(Prayer.JUMUA));
    }
}