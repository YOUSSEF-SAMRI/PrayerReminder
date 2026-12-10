package com.tawkit.b.adhkar;

import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import com.tawkit.b.storage.ContentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static com.tawkit.b.model.ContentContext.*;
import static com.tawkit.b.model.ContentType.*;
import static org.junit.jupiter.api.Assertions.*;

class AdhkarPlanTest {

    private static final Duration FIVE_MIN = Duration.ofMinutes(5);

    private AdhkarPlan plan;

    @BeforeEach
    void preparer() {
        // istighfar, tasbih, tahmid, takbir, ayat al-kursi
        plan = new AdhkarPlan(List.of(step(null), step(33), step(33), step(33), step(null)), FIVE_MIN);
    }

    private static ContentItem step(Integer repetitions) {
        return new ContentItem(DHIKR, "نص", null, AFTER_PRAYER, repetitions);
    }

    private static ContentItem add(ContentRepository repo, ContentType type, ContentContext context) {
        ContentItem item = new ContentItem(type, "نص", null, context, null);
        repo.add(item);
        return item;
    }

    @Test
    void lesEtapesDefilentSeulesParTranchesEgales() {
        assertEquals(0, plan.frameAt(Duration.ZERO).orElseThrow().stepIndex());
        assertEquals(0, plan.frameAt(Duration.ofMillis(59_999)).orElseThrow().stepIndex());
        assertEquals(1, plan.frameAt(Duration.ofSeconds(60)).orElseThrow().stepIndex());
        assertEquals(4, plan.frameAt(Duration.ofMillis(299_999)).orElseThrow().stepIndex());
    }

    @Test
    void lEcranSeFermeALaFinDuTempsTotal() {
        assertTrue(plan.frameAt(FIVE_MIN).isEmpty());
        assertTrue(plan.frameAt(FIVE_MIN.plusSeconds(10)).isEmpty());
    }

    @Test
    void unTempsNegatifEstTraiteCommeZero() {
        assertEquals(0, plan.frameAt(Duration.ofSeconds(-5)).orElseThrow().stepIndex());
    }

    @Test
    void leCompteurVaDeUnATrenteTroisSurLEtape() {
        assertEquals(1, plan.frameAt(Duration.ofSeconds(60)).orElseThrow().count());
        assertEquals(33, plan.frameAt(Duration.ofMillis(119_999)).orElseThrow().count());
        assertEquals(33, plan.frameAt(Duration.ofSeconds(60)).orElseThrow().repetitions());
    }

    @Test
    void leCompteurNeReculeJamaisEtAvanceDUnALaFois() {
        int previous = 0;
        for (long ms = 60_000; ms < 120_000; ms += 100) {
            int count = plan.frameAt(Duration.ofMillis(ms)).orElseThrow().count();
            assertTrue(count >= previous, "le compteur recule à " + ms + " ms");
            assertTrue(count - previous <= 1, "le compteur saute à " + ms + " ms");
            previous = count;
        }
        assertEquals(33, previous);
    }

    @Test
    void uneEtapeSansRepetitionNAPasDeCompteur() {
        AdhkarPlan.Frame frame = plan.frameAt(Duration.ofSeconds(10)).orElseThrow();

        assertEquals(0, frame.repetitions());
        assertEquals(0, frame.count());
    }

    @Test
    void createNePrendQueLesDhikrActifsDuBonContexteDansLOrdre() {
        ContentRepository repo = new ContentRepository();
        ContentItem premier = add(repo, DHIKR, AFTER_PRAYER);
        ContentItem inactif = add(repo, DHIKR, AFTER_PRAYER);
        inactif.setActive(false);
        add(repo, DHIKR, MORNING);
        add(repo, DUA, AFTER_PRAYER);
        ContentItem second = add(repo, DHIKR, AFTER_PRAYER);

        AdhkarPlan created = AdhkarPlan.create(repo, AFTER_PRAYER, FIVE_MIN).orElseThrow();

        assertEquals(2, created.frameAt(Duration.ZERO).orElseThrow().stepCount());
        assertSame(premier, created.frameAt(Duration.ZERO).orElseThrow().item());
        assertSame(second, created.frameAt(Duration.ofSeconds(150)).orElseThrow().item());
    }

    @Test
    void createSansEtapeDonneVide() {
        assertTrue(AdhkarPlan.create(new ContentRepository(), AFTER_PRAYER, FIVE_MIN).isEmpty());
    }

    @Test
    void desParametresInvalidesSontRefuses() {
        List<ContentItem> etapes = List.of(step(null), step(33));

        assertThrows(IllegalArgumentException.class, () -> new AdhkarPlan(List.of(), FIVE_MIN));
        assertThrows(IllegalArgumentException.class, () -> new AdhkarPlan(etapes, Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new AdhkarPlan(etapes, Duration.ofMillis(1)));
    }
}