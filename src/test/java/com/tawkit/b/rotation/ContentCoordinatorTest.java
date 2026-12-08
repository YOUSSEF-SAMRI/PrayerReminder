package com.tawkit.b.rotation;

import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import com.tawkit.b.storage.ContentRepository;
import com.tawkit.core.Event;
import com.tawkit.core.EventType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static com.tawkit.b.model.ContentContext.*;
import static com.tawkit.b.model.ContentType.*;
import static org.junit.jupiter.api.Assertions.*;

class ContentCoordinatorTest {

    private MutableClock clock;
    private FakeEventBus bus;
    private ContentRepository repo;
    private ContentCoordinator coordinator;
    private int refreshCount;

    @BeforeEach
    void preparer() {
        clock = new MutableClock();
        bus = new FakeEventBus();
        repo = new ContentRepository();
        refreshCount = 0;
        PrayerContextTracker tracker = new PrayerContextTracker(clock, Duration.ofSeconds(60), Duration.ofMinutes(30));
        coordinator = new ContentCoordinator(bus, new ContentRotator(repo), tracker, () -> refreshCount++);
        coordinator.start();
    }

    private ContentItem add(ContentType type, ContentContext context) {
        ContentItem item = new ContentItem(type, "نص", null, context, null);
        repo.add(item);
        return item;
    }

    private ContentItem next() {
        return coordinator.chooseNext().orElseThrow();
    }

    @Test
    void sansEvenementLaRotationAlterneAyatEtAhadith() {
        ContentItem a1 = add(AYAH, ANY);
        ContentItem a2 = add(AYAH, ANY);
        ContentItem h1 = add(HADITH, ANY);
        ContentItem h2 = add(HADITH, ANY);

        assertSame(a1, next());
        assertSame(h1, next());
        assertSame(a2, next());
        assertSame(h2, next());
    }

    @Test
    void apresLAdhanUneDuaAfterAdhanPasseEnPremier() {
        add(AYAH, ANY);
        ContentItem dua = add(DUA, AFTER_ADHAN);

        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "FAJR"));

        assertSame(dua, next());
    }

    @Test
    void lePremierContexteEstSuiviDeBeforeIqamaPuisLIqamaRamenePAlaRotationNormale() {
        ContentItem ayah = add(AYAH, ANY);
        ContentItem apresAdhan = add(DUA, AFTER_ADHAN);
        ContentItem avantIqama = add(DUA, BEFORE_IQAMA);

        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "DHUHR"));
        assertSame(apresAdhan, next());

        clock.advance(Duration.ofSeconds(60));
        assertSame(avantIqama, next());

        bus.publish(Event.of(EventType.IQAMA));
        assertSame(ayah, next());
    }

    @Test
    void sansDuaPourLeContexteOnRetombeSurLaRotationNormale() {
        ContentItem ayah = add(AYAH, ANY);

        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "ASR"));

        assertSame(ayah, next());
    }

    @Test
    void laPriereDuVendrediDeclencheLesDuas() {
        ContentItem dua = add(DUA, AFTER_ADHAN);

        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "JUMUA"));

        assertSame(dua, next());
    }

    @Test
    void uneNomDePriereAbsentOuInconnuEstIgnore() {
        ContentItem ayah = add(AYAH, ANY);
        add(DUA, AFTER_ADHAN);

        bus.publish(Event.of(EventType.PRAYER_TIME));                          // prière absente
        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "INCONNUE"));        // prière inconnue

        assertSame(ayah, next());
        assertEquals(0, refreshCount);
    }

    @Test
    void lAdhanEtLIqamaDeclenchentUnRafraichissement() {
        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "FAJR"));
        bus.publish(Event.of(EventType.IQAMA));

        assertEquals(2, refreshCount);
    }

    @Test
    void sansContenuLeResultatEstVide() {
        assertTrue(coordinator.chooseNext().isEmpty());
    }

    @Test
    void parsePrayerRefuseLesNomsInvalides() {
        assertTrue(ContentCoordinator.parsePrayer("FAJR").isPresent());
        assertTrue(ContentCoordinator.parsePrayer("fajr").isEmpty());   // la casse compte
        assertTrue(ContentCoordinator.parsePrayer(null).isEmpty());
    }
}