package com.tawkit.b.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ContentItemTest {

    @Test
    void unNouveauContenuEstActifEtSonContexteParDefautEstAny() {
        ContentItem item = new ContentItem(ContentType.AYAH, "نص", null, null, null);

        assertTrue(item.isActive());
        assertEquals(ContentContext.ANY, item.getContext());
        assertNotNull(item.getId());
    }

    @Test
    void deuxContenusOntDesIdentifiantsDifferents() {
        ContentItem a = new ContentItem(ContentType.DUA, "نص", null, null, null);
        ContentItem b = new ContentItem(ContentType.DUA, "نص", null, null, null);

        assertNotEquals(a.getId(), b.getId());
    }

    @Test
    void leTexteEstObligatoire() {
        assertThrows(NullPointerException.class,
                () -> new ContentItem(ContentType.AYAH, null, null, null, null));
    }
}