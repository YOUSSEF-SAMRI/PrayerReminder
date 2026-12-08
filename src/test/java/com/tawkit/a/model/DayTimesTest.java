package com.tawkit.a.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

public class DayTimesTest {

    // @Test 
    // void getReturnsTheStoredTime(){
    //     Map<Prayer,LocalTime> map = new EnumMap<>(Prayer.class);
    //     map.put(Prayer.FAJR , LocalTime.of(5,30));

    //     DayTimes day = new DayTimes(LocalDate.of(2026,11,21), map);

    //     assertEquals(LocalTime.of(5,30),day.get(Prayer.FAJR));
    //     assertTrue(day.has(Prayer.FAJR));
    //     assertFalse(day.has(Prayer.ISHA));
    // }

    // @Test  test daz
    // void modifyingTheSourceMapDoesNotChangeDayTimes(){
    //     Map<Prayer,LocalTime> map = new EnumMap<>(Prayer.class);
    //     map.put(Prayer.FAJR , LocalTime.of(5,30));

    //     DayTimes day = new DayTimes(LocalDate.of(2026,11,21) , map);

    //     map.put(Prayer.FAJR , LocalTime.of((9), 0));

    //     assertEquals(day.get(Prayer.FAJR) , LocalTime.of(5,30));
    // } 

    @Test 
    void  ShurqHasNoAdhan(){
        assertFalse(Prayer.SHURUQ.hasAdhan());
        assertTrue(Prayer.FAJR.hasAdhan());
        assertEquals(6 , Prayer.dailyPrayers().length);
    }
    @Test
    void i18nKeyUsesTheConstantName() {
        assertEquals("a.prayer.FAJR", Prayer.FAJR.i18nKey());
    }
}
