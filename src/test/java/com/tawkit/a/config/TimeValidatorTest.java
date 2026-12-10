// package com.tawkit.a.config;

// import static org.junit.jupiter.api.Assertions.*;

// import com.tawkit.a.model.Prayer;
// import java.time.LocalTime;
// import java.util.EnumMap;
// import java.util.List;
// import java.util.Map;
// import org.junit.jupiter.api.Test;

// class TimeValidatorTest {

//     /** Une configuration valide, que chaque test modifie à sa façon. */
//     private Map<Prayer, String> validTimes() {
//         Map<Prayer, String> m = new EnumMap<>(Prayer.class);
//         m.put(Prayer.FAJR, "05:30");
//         m.put(Prayer.SHURUQ, "07:00");
//         m.put(Prayer.DHUHR, "13:00");
//         m.put(Prayer.ASR, "16:00");
//         m.put(Prayer.MAGHRIB, "18:30");
//         m.put(Prayer.ISHA, "20:00");
//         return m;
//     }

//     // ---------- cas valide ----------

//     @Test
//     void validTimesProduceNoError() {
//         assertTrue(TimeValidator.validate(validTimes()).isEmpty());
//     }

//     // ---------- passe 1 : présence et format ----------

//     @Test
//     void wrongFormatIsRejectedWithAClearMessage() {
//         Map<Prayer, String> m = validTimes();
//         m.put(Prayer.FAJR, "5h30");

//         List<String> errors = TimeValidator.validate(m);

//         assertEquals(1, errors.size());
//         assertTrue(errors.get(0).contains("FAJR"));
//         assertTrue(errors.get(0).contains("5h30"));
//     }

//     @Test
//     void impossibleHourIsRejected() {
//         Map<Prayer, String> m = validTimes();
//         m.put(Prayer.ISHA, "25:00");

//         List<String> errors = TimeValidator.validate(m);

//         assertEquals(1, errors.size());
//         assertTrue(errors.get(0).contains("ISHA"));
//     }

//     @Test
//     void secondsAreRejected() {
//         Map<Prayer, String> m = validTimes();
//         m.put(Prayer.ASR, "16:00:15");

//         List<String> errors = TimeValidator.validate(m);

//         assertEquals(1, errors.size());
//         assertTrue(errors.get(0).contains("ASR"));
//     }

//     @Test
//     void singleDigitHourIsRejected() {
//         Map<Prayer, String> m = validTimes();
//         m.put(Prayer.FAJR, "5:30");

//         assertEquals(1, TimeValidator.validate(m).size());
//     }

//     @Test
//     void missingPrayerIsReported() {
//         Map<Prayer, String> m = validTimes();
//         m.remove(Prayer.MAGHRIB);

//         List<String> errors = TimeValidator.validate(m);

//         assertEquals(1, errors.size());
//         assertTrue(errors.get(0).contains("MAGHRIB"));
//     }

//     @Test
//     void blankValueIsTreatedAsMissing() {
//         Map<Prayer, String> m = validTimes();
//         m.put(Prayer.DHUHR, "   ");

//         List<String> errors = TimeValidator.validate(m);

//         assertEquals(1, errors.size());
//         assertTrue(errors.get(0).contains("DHUHR"));
//     }

//     // ---------- passe 2 : ordre ----------

//     @Test
//     void dhuhrBeforeShuruqIsRejected() {
//         Map<Prayer, String> m = validTimes();
//         m.put(Prayer.DHUHR, "06:00");

//         List<String> errors = TimeValidator.validate(m);

//         assertFalse(errors.isEmpty());
//         assertTrue(errors.get(0).contains("DHUHR"));
//     }

//     @Test
//     void identicalTimesAreRejected() {
//         Map<Prayer, String> m = validTimes();
//         m.put(Prayer.SHURUQ, "05:30");   // même heure que FAJR

//         assertFalse(TimeValidator.validate(m).isEmpty());
//     }

//     // ---------- combinaisons ----------

//     @Test
//     void formatErrorAndOrderErrorAreBothReported() {
//         Map<Prayer, String> m = validTimes();
//         m.put(Prayer.FAJR, "5h30");      // erreur de format
//         m.put(Prayer.ASR, "12:00");      // avant DHUHR (13:00)

//         assertEquals(2, TimeValidator.validate(m).size());
//     }

//     @Test
//     void unreadablePrayerDoesNotBreakTheOrderCheckOfOthers() {
//         Map<Prayer, String> m = validTimes();
//         m.put(Prayer.SHURUQ, "abc");     // illisible
//         m.put(Prayer.DHUHR, "04:00");    // avant FAJR (05:30)

//         List<String> errors = TimeValidator.validate(m);

//         assertEquals(2, errors.size());  // format de SHURUQ + ordre de DHUHR
//     }

//     // ---------- parse() ----------

//     @Test
//     void parseReturnsTheLocalTime() {
//         assertEquals(LocalTime.of(5, 30), TimeValidator.parse("05:30"));
//         assertEquals(LocalTime.of(5, 30), TimeValidator.parse(" 05:30 "));
//     }
// }