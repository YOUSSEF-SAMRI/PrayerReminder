package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AudioServiceTest {

    @TempDir
    Path dir;

    private InMemoryConfig config;
    private FakeBus bus;
    private FakeAudioPlayer player;
    private List<String> warnings;

    @BeforeEach
    void setUp() {
        config = new InMemoryConfig();
        bus = new FakeBus();
        player = new FakeAudioPlayer();
        warnings = new ArrayList<>();
        new AudioService(bus, config, player, warnings::add);
    }

    /** Crée un vrai fichier (vide) : le faux lecteur ne le lit pas, mais il doit exister. */
    private String sound(String name) throws IOException {
        return Files.writeString(dir.resolve(name), "x").toString();
    }

    @Test
    void prayerTimePlaysTheAdhanAtTheConfiguredVolume() throws IOException {
        config.set(AudioService.KEY_ADHAN, sound("adhan.wav"));
        config.set(GeneralTab.KEY_VOLUME, "60");

        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "DHUHR"));

        assertEquals(List.of("stop", "play adhan.wav @60"), player.calls);
    }

    @Test
    void fajrUsesTheSpecialAdhanWhenConfigured() throws IOException {
        config.set(AudioService.KEY_ADHAN, sound("adhan.wav"));
        config.set(AudioService.KEY_ADHAN_FAJR, sound("fajr.wav"));

        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "FAJR"));

        assertEquals(List.of("stop", "play fajr.wav @80"), player.calls);
    }

    @Test
    void fajrFallsBackToTheNormalAdhan() throws IOException {
        config.set(AudioService.KEY_ADHAN, sound("adhan.wav"));

        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "FAJR"));

        assertEquals(List.of("stop", "play adhan.wav @80"), player.calls);
    }

    @Test
    void otherPrayersNeverUseTheFajrAdhan() throws IOException {
        config.set(AudioService.KEY_ADHAN, sound("adhan.wav"));
        config.set(AudioService.KEY_ADHAN_FAJR, sound("fajr.wav"));

        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "ASR"));

        assertEquals(List.of("stop", "play adhan.wav @80"), player.calls);
    }

    @Test
    void iqamaPlaysTheIqamaAlert() throws IOException {
        config.set(AudioService.KEY_IQAMA, sound("iqama.wav"));

        bus.publish(Event.ofPrayer(EventType.IQAMA, "ISHA"));

        assertEquals(List.of("stop", "play iqama.wav @80"), player.calls);
    }

    @Test
    void beforePrayerPlaysTheScheduledAlert() throws IOException {
        config.set(AudioService.KEY_BEFORE, sound("alerte.wav"));

        bus.publish(Event.beforePrayer("ASR", 10));

        assertEquals(List.of("stop", "play alerte.wav @80"), player.calls);
    }

    @Test
    void aNewSoundAlwaysStopsThePreviousOne() throws IOException {
        config.set(AudioService.KEY_ADHAN, sound("a.wav"));
        config.set(AudioService.KEY_IQAMA, sound("b.wav"));

        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "DHUHR"));
        bus.publish(Event.ofPrayer(EventType.IQAMA, "DHUHR"));

        assertEquals(List.of("stop", "play a.wav @80", "stop", "play b.wav @80"), player.calls);
    }

    @Test
    void missingFileIsReportedAndNothingPlays() {
        config.set(AudioService.KEY_ADHAN, dir.resolve("absent.wav").toString());

        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "DHUHR"));

        assertTrue(player.calls.isEmpty(), "le son en cours n'est pas coupé pour rien");
        assertEquals(1, warnings.size());
        assertTrue(warnings.get(0).contains("absent.wav"), warnings.get(0));
    }

    @Test
    void noConfiguredSoundIsSilentWithoutWarning() {
        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "DHUHR"));
        bus.publish(Event.ofPrayer(EventType.IQAMA, "DHUHR"));

        assertTrue(player.calls.isEmpty());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void volumeIsClampedBetween0And100() throws IOException {
        config.set(AudioService.KEY_ADHAN, sound("adhan.wav"));
        config.set(GeneralTab.KEY_VOLUME, "500");

        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "DHUHR"));

        assertEquals("play adhan.wav @100", player.calls.get(1));
    }

    @Test
    void unreadableFileIsReportedWithoutThrowing() throws IOException {
        config.set(AudioService.KEY_ADHAN, sound("adhan.wav"));
        player.failure = new IOException("format non géré");

        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "DHUHR")); // ne doit pas lever

        assertEquals(1, warnings.size());
        assertTrue(warnings.get(0).contains("format non géré"), warnings.get(0));
    }

    /** Bus synchrone pour les tests : publish() appelle directement les abonnés. */
    private static class FakeBus implements EventBus {
        private final Map<EventType, List<Consumer<Event>>> handlers = new EnumMap<>(EventType.class);

        @Override
        public void publish(Event event) {
            handlers.getOrDefault(event.type(), List.of()).forEach(h -> h.accept(event));
        }

        @Override
        public void subscribe(EventType type, Consumer<Event> handler) {
            handlers.computeIfAbsent(type, t -> new ArrayList<>()).add(handler);
        }
    }
}