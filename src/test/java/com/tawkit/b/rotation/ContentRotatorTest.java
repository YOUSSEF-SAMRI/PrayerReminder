package com.tawkit.b.rotation;

import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import com.tawkit.b.storage.ContentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.tawkit.b.model.ContentContext.*;
import static com.tawkit.b.model.ContentType.*;
import static org.junit.jupiter.api.Assertions.*;

class ContentRotatorTest {

    private ContentRepository repo;
    private ContentRotator rotator;

    @BeforeEach
    void preparer() {
        repo = new ContentRepository();
        rotator = new ContentRotator(repo);
    }

    private ContentItem add(ContentType type, ContentContext context) {
        ContentItem item = new ContentItem(type, "نص", null, context, null);
        repo.add(item);
        return item;
    }

    @Test
    void surCentRotationsAucuneRepetitionImmediate() {
        add(AYAH, ANY);
        add(AYAH, ANY);
        add(AYAH, ANY);

        String previous = null;
        for (int n = 0; n < 100; n++) {
            ContentItem current = rotator.next(AYAH, ANY).orElseThrow();
            assertNotEquals(previous, current.getId());
            previous = current.getId();
        }
    }

    @Test
    void lesContenusSontProposesEnBoucleDansLOrdre() {
        ContentItem a = add(AYAH, ANY);
        ContentItem b = add(AYAH, ANY);
        ContentItem c = add(AYAH, ANY);

        assertSame(a, rotator.next(AYAH, ANY).orElseThrow());
        assertSame(b, rotator.next(AYAH, ANY).orElseThrow());
        assertSame(c, rotator.next(AYAH, ANY).orElseThrow());
        assertSame(a, rotator.next(AYAH, ANY).orElseThrow());
    }

    @Test
    void seulsLesContenusDuBonContexteSontChoisis() {
        add(DUA, ANY);
        ContentItem apresAdhan = add(DUA, AFTER_ADHAN);

        for (int n = 0; n < 5; n++) {
            assertSame(apresAdhan, rotator.next(DUA, AFTER_ADHAN).orElseThrow());
        }
    }

    @Test
    void unContenuInactifEstIgnore() {
        ContentItem actif = add(HADITH, ANY);
        ContentItem inactif = add(HADITH, ANY);
        inactif.setActive(false);

        for (int n = 0; n < 3; n++) {
            assertSame(actif, rotator.next(HADITH, ANY).orElseThrow());
        }
    }

    @Test
    void avecUnSeulContenuOnLeRenvoieCarIlNYaPasDAutreChoix() {
        ContentItem seul = add(AYAH, ANY);

        assertSame(seul, rotator.next(AYAH, ANY).orElseThrow());
        assertSame(seul, rotator.next(AYAH, ANY).orElseThrow());
    }

    @Test
    void sansContenuLeResultatEstVide() {
        assertTrue(rotator.next(AYAH, ANY).isEmpty());
    }

    @Test
    void unContenuAjouteApparaitSansRedemarrage() {
        ContentItem a = add(AYAH, ANY);
        ContentItem b = add(AYAH, ANY);
        assertSame(a, rotator.next(AYAH, ANY).orElseThrow());

        ContentItem c = add(AYAH, ANY);   // ajouté en cours de route

        assertSame(b, rotator.next(AYAH, ANY).orElseThrow());
        assertSame(c, rotator.next(AYAH, ANY).orElseThrow());
    }
}