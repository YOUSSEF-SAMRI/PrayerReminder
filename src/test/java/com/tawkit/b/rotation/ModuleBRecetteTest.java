package com.tawkit.b.rotation;

import com.tawkit.a.model.Prayer;
import com.tawkit.b.adhkar.AdhkarPlan;
import com.tawkit.b.adhkar.AdhkarSchedule;
import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import com.tawkit.b.review.ContentsLint;
import com.tawkit.b.storage.ContentFileStore;
import com.tawkit.b.storage.ContentManager;
import com.tawkit.core.Event;
import com.tawkit.core.EventType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Recette du module B sans écran : démarrage, rotation, journée de prière, adhkar, saisie des contenus. */
class ModuleBRecetteTest {

    @TempDir
    Path dossier;

    private MutableClock clock;
    private FakeEventBus bus;
    private ContentManager manager;
    private ContentCoordinator coordinator;

    @BeforeEach
    void demarrer() throws IOException {
        clock = new MutableClock();
        bus = new FakeEventBus();
        manager = new ContentManager(new ContentFileStore(dossier.resolve("contents.json")));
        manager.start();                              // premier lancement : contenus par défaut
        PrayerContextTracker tracker = new PrayerContextTracker(clock, Duration.ofSeconds(60), Duration.ofMinutes(30));
        coordinator = new ContentCoordinator(bus, new ContentRotator(manager.getRepository()), tracker, () -> { });
        coordinator.start();
    }

    @Test
    void auPremierLancementLeFichierEstCreeAvecTousLesTypesDeContenus() {
        assertTrue(Files.exists(dossier.resolve("contents.json")));
        Set<ContentType> types = EnumSet.noneOf(ContentType.class);
        for (ContentItem item : manager.getRepository().findAll()) {
            types.add(item.getType());
        }
        assertTrue(types.containsAll(Set.of(ContentType.AYAH, ContentType.DUA, ContentType.HADITH, ContentType.DHIKR)));
    }

    @Test
    void surCentRotationsAucunContenuNEstRepeteDeSuite() {
        String precedent = null;
        for (int tour = 0; tour < 100; tour++) {
            ContentItem courant = coordinator.chooseNext().orElseThrow();
            assertNotEquals(precedent, courant.getId(), "répétition au tour " + tour);
            precedent = courant.getId();
        }
    }

    @Test
    void uneJourneeDePriereEnchaineAdhanIqamaEtRetourALaNormale() {
        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "FAJR"));
        ContentItem apresAdhan = coordinator.chooseNext().orElseThrow();
        assertEquals(ContentType.DUA, apresAdhan.getType());
        assertEquals(ContentContext.AFTER_ADHAN, apresAdhan.getContext());

        clock.advance(Duration.ofSeconds(60));
        ContentItem avantIqama = coordinator.chooseNext().orElseThrow();
        assertEquals(ContentType.DUA, avantIqama.getType());
        assertEquals(ContentContext.BEFORE_IQAMA, avantIqama.getContext());

        bus.publish(Event.of(EventType.IQAMA));
        assertNotEquals(ContentType.DUA, coordinator.chooseNext().orElseThrow().getType());
    }

    @Test
    void chaqueSerieDAdhkarPrevueApresUnePriereADesEtapes() {
        for (Prayer priere : new Prayer[] {Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA, Prayer.JUMUA}) {
            for (ContentContext serie : AdhkarSchedule.contextsAfter(Optional.of(priere), true, true)) {
                assertTrue(AdhkarPlan.create(manager.getRepository(), serie, Duration.ofMinutes(5)).isPresent(),
                        priere + " / " + serie);
            }
        }
        assertTrue(AdhkarSchedule.contextsAfter(Optional.of(Prayer.FAJR), true, true).contains(ContentContext.MORNING));
        assertTrue(AdhkarSchedule.contextsAfter(Optional.of(Prayer.ASR), true, true).contains(ContentContext.EVENING));
    }

    @Test
    void lesContenusParDefautNeContiennentAucuneErreurDeSaisie() {
        var problemes = ContentsLint.check(manager.getRepository().findAll());

        assertEquals(0, ContentsLint.count(problemes, ContentsLint.Level.ERREUR), problemes.toString());
    }

    @Disabled("À activer quand les textes validés remplacent les textes provisoires")
    @Test
    void lesContenusLivresNeContiennentPlusDeTextesProvisoires() {
        var problemes = ContentsLint.check(manager.getRepository().findAll());

        assertTrue(problemes.stream().noneMatch(p -> p.message().contains("provisoire")), problemes.toString());
    }
}